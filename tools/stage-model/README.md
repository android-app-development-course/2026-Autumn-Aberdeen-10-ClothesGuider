# 参考模特与空心衣物资产

当前版本为 v2：按用户提供的正面人偶图制作象牙白成人陈列模特，保留关节线、黑色长发、面部彩绘与耳饰；侧背面为推定造型，不是照片扫描或个人身体重建。八件衣物为独立建模的空心衣壳，有内外壁与真实开口，按同一坐标穿到完整人体外。没有通过隐藏大块身体来掩盖准备好的衣服穿模。

## 重建与检查

需要 Blender 4.5.1 LTS 与 Python 3，无额外 Python 包。

```sh
/Applications/Blender.app/Contents/MacOS/Blender --background --factory-startup --python tools/stage-model/build_stage.py
/Applications/Blender.app/Contents/MacOS/Blender --background output/stage-model-v2/authoring.blend --python tools/stage-model/verify_authoring_fit.py
python3 tools/stage-model/verify_hollow_glbs.py
```

生成运行 GLB 与候选清单 `tools/stage-model/legacy-assets/stage-manifest-v2.pending.json`，独立模型 `dist/stage-models/reference-mannequin-v2.glb`，八件衣物 `dist/stage-models/garments/*.glb`，可编辑场景 `output/stage-model-v2/authoring.blend`。检查通过后将候选清单替换 `stage-manifest.json`，执行 `python3 tools/stage-model/verify_asset.py` 检查运行包哈希、稳定 ID、节点归属和 15 套面数预算。预览可用 `render_pair_checks_v2.py` 渲染。

空心检查读取实际导出的 GLB，焊接 UV 缝位置后检查连通性、流形边与欧拉示性数：上衣四口、裤子三口、裙子两口。厚度检查在 Blender 场景中射线测量内外壁，并检查所有主衣壳三角面中心与身体的有符号间距。它不构成任意两三角形之间零相交的数学证明，须结合四方向画面验收。衣物是静态裁形与有限碰撞松弛，未实现实时布料物理或尺码预测。

## 素材与生成记录

原始 `clothes/` 八张 JPG 和用户原 HTML 均保持不变。参考图保存在 `references/mannequin-reference.png`。人体仅复用 MakeHuman v1.3.0 的 CC0 图形数据与成年形态目标，没有复制 AGPL 程序源码。许可见 `vendor/makehuman/LICENSE.md`，来源与 SHA-256 见 `sources.json`。服装、发型与配饰几何由本项目脚本制作。

内置 `image_gen` 仅生成了两张位图纹理，不负责三维建模：

- 面部彩绘：编辑模式；[输出](textures/face-paint-source-v2.png)、[完整提示词](textures/face-paint-v2.prompt.txt)、[来源记录](textures/face-paint-v2.provenance.json)。
- 黑发纤维：生成模式；[输出](textures/hair-fibers-source-v2.png)、[完整提示词](textures/hair-fibers-v2.prompt.txt)、[来源记录](textures/hair-fibers-v2.provenance.json)。

官方图形数据授权：https://static.makehumancommunity.org/about/license.html 。Filament 1.66.0 运行库使用 Apache-2.0，三个依赖保持一致版本。
