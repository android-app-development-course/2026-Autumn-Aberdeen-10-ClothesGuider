"""Run after loading the authoring blend: render all existing pairs, and every hollow garment alone."""
import bpy,json,math,sys
from pathlib import Path
from mathutils import Vector
ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(Path(__file__).parent))
from studio_geometry import hide_tree
manifest=ROOT/'tools/stage-model/legacy-assets/stage-manifest-v2.pending.json'
if not manifest.exists():manifest=manifest.with_name('stage-manifest.json')
m=json.loads(manifest.read_text())
scene=bpy.context.scene;actor=bpy.data.objects['avatar_root'];camera=scene.camera
out=ROOT/'output/stage-model-v2/pair-checks';out.mkdir(parents=True,exist_ok=True)
scene.render.resolution_x=450;scene.render.resolution_y=675
for ti,top in enumerate(m['garments'][:3]):
 for bi,bottom in enumerate(m['garments'][3:]):
  for row in m['garments']:hide_tree(bpy.data.objects[row['nodeGroup']],row not in [top,bottom])
  for angle in [0,90,180,270]:
   actor.rotation_euler.z=math.radians(angle)
   scene.render.filepath=str(out/f'pair-{ti+1}-{bi+1}-{angle}.png');bpy.ops.render.render(write_still=True)
# Clothes-only renders show genuine interior surfaces and ports, without any mannequin geometry.
for obj in actor.children:hide_tree(obj,True)
bpy.data.objects['stage_plinth'].hide_render=True
actor.rotation_euler.z=0
out=ROOT/'output/stage-model-v2/garment-checks';out.mkdir(parents=True,exist_ok=True)
for row in m['garments']:
 garment=bpy.data.objects[row['nodeGroup']];hide_tree(garment,False)
 points=[child.matrix_world@v.co for child in garment.children_recursive if child.type=='MESH' for v in child.data.vertices]
 zmin=min(p.z for p in points);zmax=max(p.z for p in points);center=(zmin+zmax)/2
 camera.location=(0,-3.5,center+.26);camera.rotation_euler=(Vector((0,-.035,center))-camera.location).to_track_quat('-Z','Y').to_euler()
 camera.data.ortho_scale=max(.64,(zmax-zmin)*1.22)
 scene.render.filepath=str(out/(row['itemId']+'.png'));bpy.ops.render.render(write_still=True)
 hide_tree(garment,True)
print('SIXTY_PAIR_VIEWS_AND_EIGHT_HOLLOW_VIEWS_RENDERED')
