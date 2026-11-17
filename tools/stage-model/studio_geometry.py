"""Blender-native reusable authoring primitives for the reference mannequin and hollow clothes."""
import bpy, math
from mathutils import Vector

OBJECTS=[]
def material(name,color,roughness=.6,metallic=0):
    m=bpy.data.materials.new(name);m.use_nodes=True;m.diffuse_color=(*color,1)
    p=m.node_tree.nodes['Principled BSDF'];p.inputs['Base Color'].default_value=(*color,1)
    p.inputs['Roughness'].default_value=roughness;p.inputs['Metallic'].default_value=metallic
    return m

def group(name,parent=None):
    o=bpy.data.objects.new(name,None);bpy.context.collection.objects.link(o);o.parent=parent;OBJECTS.append(o);return o

def mesh(name,vertices,faces,mat,parent=None,register=True):
    d=bpy.data.meshes.new(name);d.from_pydata(vertices,[],faces);d.update()
    o=bpy.data.objects.new(name,d);bpy.context.collection.objects.link(o);o.parent=parent
    if mat:o.data.materials.append(mat)
    for p in d.polygons:p.use_smooth=True
    if register:OBJECTS.append(o)
    return o

def apply(o,modifier):
    bpy.ops.object.select_all(action='DESELECT');o.select_set(True);bpy.context.view_layer.objects.active=o
    bpy.ops.object.modifier_apply(modifier=modifier.name);o.select_set(False)

def sphere(name,location,scale,mat,parent=None,segments=32,rings=20):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=segments,ring_count=rings,location=location)
    o=bpy.context.object;o.name=name;o.parent=parent;o.scale=scale
    bpy.ops.object.transform_apply(location=False,rotation=False,scale=True)
    o.data.materials.append(mat)
    for p in o.data.polygons:p.use_smooth=True
    o.select_set(False);OBJECTS.append(o);return o

def line(name,coords,radius,mat,parent=None,resolution=5,bevel_resolution=2):
    d=bpy.data.curves.new(name,'CURVE');d.dimensions='3D';d.resolution_u=resolution;d.bevel_depth=radius;d.bevel_resolution=bevel_resolution
    s=d.splines.new('BEZIER');s.bezier_points.add(len(coords)-1)
    for p,q in zip(s.bezier_points,coords):p.co=q;p.handle_left_type='AUTO';p.handle_right_type='AUTO'
    o=bpy.data.objects.new(name,d);bpy.context.collection.objects.link(o);o.parent=parent;o.data.materials.append(mat)
    bpy.ops.object.select_all(action='DESELECT');o.select_set(True);bpy.context.view_layer.objects.active=o
    bpy.ops.object.convert(target='MESH');o.select_set(False);OBJECTS.append(o);return o

def interpolate(z,knots):
    if z<=knots[0][0]:return knots[0][1]
    for (a,x),(b,y) in zip(knots,knots[1:]):
        if z<=b:return x+(y-x)*(z-a)/(b-a)
    return knots[-1][1]

def recalculate(o):
    import bmesh
    bm=bmesh.new();bm.from_mesh(o.data);bmesh.ops.recalc_face_normals(bm,faces=list(bm.faces));bm.to_mesh(o.data);bm.free()

def project_face_uv(o,mat):
    o.data.materials.clear();o.data.materials.append(mat)
    uv=o.data.uv_layers.new(name='Face projection')
    for p in o.data.polygons:
        for li in p.loop_indices:
            q=o.data.vertices[o.data.loops[li].vertex_index].co+o.location
            uv.data[li].uv=(.5+q.x/.190,(q.z-1.490)/.225)
    return o

def ellipse(name,z,rx,ry,mat,parent,y=0,radius=.00065):
    return line(name,[(rx*math.sin(i*math.tau/64),y-ry*math.cos(i*math.tau/64),z) for i in range(65)],radius,mat,parent)

def hide_tree(parent,hidden):
    for o in [parent,*parent.children_recursive]:o.hide_render=hidden

def preview_scene(out,actor,angles=(0,90,180,270),prefix='outfit'):
    scene=bpy.context.scene;scene.render.engine='BLENDER_EEVEE_NEXT';scene.render.resolution_x=600;scene.render.resolution_y=900;scene.render.resolution_percentage=100
    scene.render.image_settings.file_format='PNG';scene.view_settings.view_transform='AgX'
    world=bpy.data.worlds.new('Soft neutral world');scene.world=world;world.use_nodes=True
    world.node_tree.nodes['Background'].inputs[0].default_value=(.32,.32,.32,1);world.node_tree.nodes['Background'].inputs[1].default_value=.45
    for name,loc,power,size in [('Key',(-2,-3,4),220,4),('Fill',(2,-2,2),140,3),('Rim',(0,2,3),240,3)]:
        d=bpy.data.lights.new(name,'AREA');d.energy=power;d.shape='DISK';d.size=size
        o=bpy.data.objects.new(name,d);scene.collection.objects.link(o);o.location=loc;o.rotation_euler=(Vector((0,0,1))-o.location).to_track_quat('-Z','Y').to_euler()
    camd=bpy.data.cameras.new('Preview');cam=bpy.data.objects.new('Preview',camd);scene.collection.objects.link(cam);scene.camera=cam
    cam.location=(0,-3.5,1.0);cam.rotation_euler=(Vector((0,0,.9))-cam.location).to_track_quat('-Z','Y').to_euler();camd.type='ORTHO';camd.ortho_scale=2.05
    out.mkdir(parents=True,exist_ok=True)
    bpy.ops.wm.save_as_mainfile(filepath=str(out/'authoring.blend'))
    for a in angles:
        actor.rotation_euler.z=math.radians(a);scene.render.filepath=str(out/f'{prefix}-{a}.png');bpy.ops.render.render(write_still=True)
