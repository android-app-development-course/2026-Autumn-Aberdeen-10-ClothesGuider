package cn.yizhuang.app.ui.studio.stage

import android.opengl.Matrix
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Choreographer
import android.view.Surface
import android.view.TextureView
import com.google.android.filament.*
import com.google.android.filament.android.UiHelper
import com.google.android.filament.gltfio.*
import cn.yizhuang.app.data.*
import java.nio.ByteBuffer

/** All Filament calls are made on the UI/render owner thread. No per-frame disk/network work. */
class FilamentStageRenderer(
    private val texture: TextureView,
    private val bundle: StageBundle,
    private val onReady: () -> Unit,
    private val onReceipt: (StageReceipt) -> Unit,
    private val onError: () -> Unit,
) : Choreographer.FrameCallback {
    companion object {
        private var librariesLoaded = false
        fun initialize() {
            if (!librariesLoaded) { Filament.init(); Gltfio.init(); librariesLoaded = true }
        }
    }
    private val engine: Engine
    private val renderer: Renderer
    private val view: com.google.android.filament.View
    private val scene: Scene
    private val camera: Camera
    private val cameraEntity: Int
    private val helper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK)
    private val provider: UbershaderProvider
    private val loader: AssetLoader
    private val resources: ResourceLoader
    private val ambient: IndirectLight
    private val lights = mutableListOf<Int>()
    private var swapChain: SwapChain? = null
    private var asset: FilamentAsset? = null
    private var disposed = false
    private var active = false
    private var frameScheduled = false
    private var added = false
    private var frames = 0
    private var choice = StageChoice()
    private var rotation = 0f
    private var dirty = true
    private var remainingFrames = 4
    private var actor = 0
    private var originalTransform = FloatArray(16)
    private val rotateTransform = FloatArray(16)
    private val combinedTransform = FloatArray(16)
    private var roles = emptyMap<Int, String?>()
    private var actorMembers = emptySet<Int>()
    private var avatarVisible = true
    private var publishedRevision = -1L
    private var publishedYaw = -1f
    private val bodyNodes = setOf("body_covered_torso", "body_covered_pelvis", "body_upper_arms", "body_forearms", "body_wrists", "body_legs", "body_feet")
    private var healthy = true
    private var materialsPending = 0
    private var pixelsVerified = false
    private var readbackPending = false
    private var warmupStarted = SystemClock.elapsedRealtime()
    private val callbackHandler = Handler(Looper.getMainLooper())
    init {
        initialize()
        engine = Engine.create(Engine.Backend.OPENGL)
        renderer = engine.createRenderer()
        renderer.clearOptions = Renderer.ClearOptions().apply {
            clear = true; discard = true; clearColor = floatArrayOf(0f, 0f, 0f, 0f)
        }
        scene = engine.createScene()
        view = engine.createView().apply {
            scene = this@FilamentStageRenderer.scene
            blendMode = com.google.android.filament.View.BlendMode.TRANSLUCENT
            antiAliasing = com.google.android.filament.View.AntiAliasing.FXAA
            ambientOcclusionOptions = com.google.android.filament.View.AmbientOcclusionOptions().apply { enabled = true; radius = .16f; intensity = .8f }
        }
        cameraEntity = EntityManager.get().create()
        camera = engine.createCamera(cameraEntity).apply {
            setExposure(16f, 1f / 125f, 100f)
            lookAt(0.0, .92, 3.25, 0.0, .88, 0.0, 0.0, 1.0, 0.0)
        }
        view.camera = camera
        ambient = IndirectLight.Builder().irradiance(1, floatArrayOf(.60f, .60f, .60f)).intensity(32_000f).build(engine)
        scene.indirectLight = ambient
        fun light(x: Float, y: Float, z: Float, intensity: Float, shadow: Boolean) {
            val e = EntityManager.get().create()
            LightManager.Builder(LightManager.Type.DIRECTIONAL).color(1f, .94f, .86f)
                .intensity(intensity).direction(x, y, z).castShadows(shadow).build(engine, e)
            scene.addEntity(e); lights.add(e)
        }
        light(-.6f, -1f, -.8f, 45_000f, false)
        light(.8f, -.3f, .5f, 25_000f, false)
        provider = UbershaderProvider(engine)
        loader = AssetLoader(engine, provider, EntityManager.get())
        resources = ResourceLoader(engine)
        texture.isOpaque = false
        helper.isOpaque = false
        helper.renderCallback = object : UiHelper.RendererCallback {
            override fun onNativeWindowChanged(surface: Surface) {
                if (disposed) return
                swapChain?.let(engine::destroySwapChain)
                swapChain = engine.createSwapChain(surface, helper.swapChainFlags)
                remainingFrames = 4; schedule()
            }
            override fun onDetachedFromSurface() {
                swapChain?.let { engine.destroySwapChain(it); engine.flushAndWait() }; swapChain = null
            }
            override fun onResized(width: Int, height: Int) {
                if (disposed || height == 0) return
                view.viewport = Viewport(0, 0, width, height)
                camera.setProjection(35.0, width.toDouble() / height, .05, 20.0, Camera.Fov.VERTICAL)
                remainingFrames = 4; schedule()
            }
        }
        helper.attachTo(texture)
        try {
            val buffer = ByteBuffer.allocateDirect(bundle.bytes.size).put(bundle.bytes).apply { flip() }
            asset = requireNotNull(loader.createAsset(buffer))
            val a = asset!!
            actor = a.getFirstEntityByName("avatar_root")
            require(actor != 0)
            originalTransform = engine.transformManager.getTransform(engine.transformManager.getInstance(actor), FloatArray(16))
            val groups = bundle.garments.map { it.nodeGroup }.toSet() + bundle.hairNodes + bodyNodes + setOf("base_upper", "base_lower")
            require(groups.all { a.getFirstEntityByName(it) != 0 })
            roles = a.renderableEntities.associateWith { entity ->
                var parent = entity; var role: String? = null; var hops = 0
                while (parent != 0 && hops++ < 50) {
                    val name = a.getName(parent)
                    if (name in groups) { role = name; break }
                    val instance = engine.transformManager.getInstance(parent)
                    parent = if (instance != 0) engine.transformManager.getParent(instance) else 0
                }
                role
            }
            actorMembers = a.renderableEntities.filter { entity ->
                var p = entity; var hops = 0
                while (p != 0 && p != actor && hops++ < 50) {
                    val instance = engine.transformManager.getInstance(p)
                    p = if (instance != 0) engine.transformManager.getParent(instance) else 0
                }
                p == actor
            }.toSet()
            require(resources.asyncBeginLoad(a))
            val materials = a.instance.materialInstances.map { it.material }.distinctBy { it.nativeObject }
            materialsPending = materials.size
            materials.forEach { material ->
                material.compile(Material.CompilerPriorityQueue.HIGH, Material.UserVariantFilterBit.DIRECTIONAL_LIGHTING,
                    callbackHandler, Runnable {
                        if (!disposed) { materialsPending--; remainingFrames = 4; schedule() }
                    })
            }
            engine.flush()
            a.releaseSourceData()
        } catch (_: Exception) { healthy = false; onError() }
    }
    fun update(next: StageChoice, yaw: Float, showAvatar: Boolean = true) {
        if (disposed) return
        val angle = StageRules.yaw(yaw)
        if (next != choice || angle != rotation || showAvatar != avatarVisible) {
            choice = next; rotation = angle; avatarVisible = showAvatar; dirty = true; remainingFrames = 4; schedule()
        }
    }
    fun resume() {
        if (disposed || active || !healthy) return
        active = true; remainingFrames = 4
        if (!pixelsVerified) warmupStarted = SystemClock.elapsedRealtime()
        schedule()
    }
    private fun schedule() {
        if (active && !disposed && healthy && !frameScheduled) {
            frameScheduled = true; Choreographer.getInstance().postFrameCallback(this)
        }
    }
    fun pause() { active = false; frameScheduled = false; Choreographer.getInstance().removeFrameCallback(this) }
    private fun applyChoice(): Pair<String?, String?> {
        val upper = bundle.garments.firstOrNull { it.itemId == choice.topId && it.slot == "upper" }
        val lower = bundle.garments.firstOrNull { it.itemId == choice.lowerId && it.slot == "lower" }
        val shown = setOfNotNull(upper?.nodeGroup, lower?.nodeGroup, bundle.hairNodes.getOrNull(choice.hairIndex))
        val hiddenBody = (upper?.hideBodyNodes ?: setOf("body_covered_torso")) +
            (lower?.hideBodyNodes ?: setOf("body_covered_pelvis")) + "body_feet"
        roles.forEach { (entity, group) ->
            val garmentPart = group in bundle.garments.map { it.nodeGroup } || group == "base_upper" || group == "base_lower"
            val modelAllowed = avatarVisible || entity !in actorMembers || garmentPart
            val visible = modelAllowed && when (group) {
                null -> true
                "base_upper" -> upper == null
                "base_lower" -> lower == null
                else -> if (group in bodyNodes) group !in hiddenBody else group in shown
            }
            val instance = engine.renderableManager.getInstance(entity)
            if (instance != 0) engine.renderableManager.setLayerMask(instance, 0xff, if (visible) 1 else 0)
        }
        Matrix.setRotateM(rotateTransform, 0, rotation, 0f, 1f, 0f)
        Matrix.multiplyMM(combinedTransform, 0, rotateTransform, 0, originalTransform, 0)
        engine.transformManager.setTransform(engine.transformManager.getInstance(actor), combinedTransform)
        dirty = false
        return upper?.itemId to lower?.itemId
    }
    override fun doFrame(frameTimeNanos: Long) {
        frameScheduled = false
        if (!active || disposed || !healthy) return
        val a = asset ?: return
        try {
            if (!added) resources.asyncUpdateLoad()
            if (!added && resources.asyncGetLoadProgress() >= 1f) {
                applyChoice(); scene.addEntities(a.entities); added = true
            }
            if (!pixelsVerified && SystemClock.elapsedRealtime() - warmupStarted > 15_000) {
                android.util.Log.e("StageRenderer", "Warmup timed out: shaders=$materialsPending, loaded=${resources.asyncGetLoadProgress()}, frames=$frames")
                healthy = false; pause(); onError(); return
            }
            if (!helper.isReadyToRender || swapChain == null) return
            if (!added) {
                // begin/endFrame also drains asynchronous upload and compilation callbacks.
                if (renderer.beginFrame(swapChain!!, frameTimeNanos)) { renderer.render(view); renderer.endFrame() }
                return
            }
            val identities = if (dirty) applyChoice() else bundle.garments.let { rows ->
                rows.firstOrNull { it.itemId == choice.topId && it.slot == "upper" }?.itemId to
                    rows.firstOrNull { it.itemId == choice.lowerId && it.slot == "lower" }?.itemId
            }
            // Static pose: render on changes / warm-up only, rather than continuously heating an idle device.
            if ((remainingFrames > 0 || !pixelsVerified) && renderer.beginFrame(swapChain!!, frameTimeNanos)) {
                renderer.render(view)
                if (!pixelsVerified && !readbackPending) verifyFirstImage()
                renderer.endFrame(); remainingFrames = (remainingFrames - 1).coerceAtLeast(0); frames++
                if (pixelsVerified && (publishedRevision != choice.revision || publishedYaw != rotation || remainingFrames == 0)) {
                    publishedRevision = choice.revision; publishedYaw = rotation
                    onReceipt(StageReceipt(identities.first, identities.second, rotation, choice.revision, frames, avatarVisible))
                }
            }
        } catch (failure: Exception) { android.util.Log.e("StageRenderer", "Stage rendering failed", failure); healthy = false; pause(); onError() }
        finally { if (!pixelsVerified || !added || remainingFrames > 0) schedule() }
    }
    /** Read back a small central body region once: shader compilation must produce pixels before ready. */
    private fun verifyFirstImage() {
        val viewport = view.viewport
        val width = minOf(64, viewport.width); val height = minOf(64, viewport.height)
        if (width <= 0 || height <= 0) return
        readbackPending = true
        val bytes = ByteBuffer.allocateDirect(width * height * 4)
        val descriptor = Texture.PixelBufferDescriptor(bytes, Texture.Format.RGBA, Texture.Type.UBYTE, 1)
        descriptor.setCallback(callbackHandler, Runnable {
            if (disposed) return@Runnable
            readbackPending = false
            var opaque = 0
            for (pixel in 0 until width * height) if ((bytes.get(pixel * 4 + 3).toInt() and 0xff) > 32) opaque++
            if (opaque > width * height / 100 && materialsPending == 0) { pixelsVerified = true; remainingFrames = 4; onReady() }
            schedule()
        })
        renderer.readPixels((viewport.width - width) / 2, (viewport.height - height) / 2, width, height, descriptor)
    }
    fun destroy() {
        if (disposed) return
        pause(); helper.detach(); disposed = true
        resources.asyncCancelLoad()
        asset?.let { scene.removeEntities(it.entities); loader.destroyAsset(it) }; asset = null
        loader.destroy(); provider.destroyMaterials(); provider.destroy(); resources.destroy()
        lights.forEach { engine.destroyEntity(it); EntityManager.get().destroy(it) }
        engine.destroyIndirectLight(ambient)
        engine.destroyRenderer(renderer); engine.destroyView(view); engine.destroyScene(scene)
        engine.destroyCameraComponent(cameraEntity); EntityManager.get().destroy(cameraEntity)
        engine.destroy()
    }
}
