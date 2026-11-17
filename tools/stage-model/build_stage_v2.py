"""Build the supplied-reference mannequin and eight independently authored hollow clothing assets."""
import bpy,sys,json,math,hashlib
from pathlib import Path
ROOT=Path(__file__).resolve().parents[2];sys.path.insert(0,str(Path(__file__).parent))
from studio_geometry import *
from mannequin_v2 import build,make_hair
from garment_shells_v2 import *
OUT=ROOT/'tools/stage-model/legacy-assets';WORK=ROOT/'output/stage-model-v2';INDIVIDUAL=ROOT/'dist/stage-models/garments'
for d in [OUT,WORK,INDIVIDUAL]:d.mkdir(parents=True,exist_ok=True)
bpy.ops.object.select_all(action='SELECT');bpy.ops.object.delete(use_global=False)
actor=group('avatar_root');body=build(ROOT,actor)
hairs=[make_hair(actor,body,style,key) for style,key in [('wave','hair_reference_wave'),('bun','hair_bun'),('bob','hair_bob'),('curtain','hair_curtain')]]
for h in hairs:hide_tree(h,True)
hide_tree(hairs[0],False)
ivory=material('Ivory woven fabric',(.77,.74,.68),.86)
detail={'ivory':ivory,'leather':material('Soft brown leather',(.095,.055,.029),.68),'gold':material('Warm buckle',(.43,.31,.14),.34,.65),'stripe':material('Striped collar',(.17,.17,.18),.8),'tie':material('Blue grey tie',(.21,.34,.42),.83),'stitch':material('Taupe stitching',(.34,.28,.21),.87)}
materials={'oat':material('Oatmeal knit',(.46,.36,.25),.89),'yellow':material('Pale yellow cardigan',(.79,.67,.33),.86),'black':material('Black jersey',(.020,.018,.020),.88),'denim':material('Faded blue denim',(.32,.47,.54),.91),'brown':material('Brown skirt',(.24,.12,.057),.85),'plaid':material('Brown plaid',(.22,.15,.10),.87),'charcoal':material('Charcoal pleats',(.065,.071,.080),.87)}
garments={}
for item,kind,mat in [('sample-oatmeal-top','asymmetric',materials['oat']),('sample-yellow-cardigan','cardigan',materials['yellow']),('sample-black-collar-top','black',materials['black'])]:
 print('BUILD',item,flush=True);garments[item]=build_top(item,kind,body,actor,mat,detail)
for item,mat,denim in [('sample-ivory-trousers',ivory,False),('sample-lace-jeans',materials['denim'],True)]:
 print('BUILD',item,flush=True);garments[item]=build_pants(item,body,actor,mat,detail,denim)
for item,kind,mat in [('sample-brown-asymmetric-skirt','asymmetric',materials['brown']),('sample-plaid-ruffle-skirt','plaid',materials['plaid']),('sample-charcoal-pleated-skirt','pleated',materials['charcoal'])]:
 print('BUILD',item,flush=True);garments[item]=build_skirt(item,kind,body,actor,mat,detail)
apply_fabric_uv(SHELLS['sample-plaid-ruffle-skirt'],'plaid',(.3,.2,.1))
for child in garments['sample-plaid-ruffle-skirt'].children:
 if child.name.startswith('sewn_ruffle_'):apply_fabric_uv(child,'plaid',(.3,.2,.1))
apply_fabric_uv(SHELLS['sample-lace-jeans'],'denim',(.32,.47,.54))
# Fit front hair tresses outside the widest of the three shirt shells.
from mathutils.bvhtree import BVHTree
from mathutils import Vector
bvhs=[BVHTree.FromObject(SHELLS[item],bpy.context.evaluated_depsgraph_get()) for item in list(garments)[:3]]
for h in hairs:
 for strand in h.children:
  if strand.type=='MESH' and strand.name.startswith('front_wave_'):
   for v in strand.data.vertices:
    q=v.co
    if q.z<1.55:
     fronts=[]
     for bvh in bvhs:
      hit,_,_,_=bvh.ray_cast(Vector((q.x,-.5,q.z)),Vector((0,1,0)),1)
      if hit is not None:fronts.append(hit.y)
     if fronts:q.y=min(q.y,min(fronts)-.006)
   strand.data.update()
# Neutral independent underlayers are shown only for a slot whose personal item has no prepared asset.
base_upper=group('base_upper',actor);base_lower=group('base_lower',actor)
basic=loft('neutral_base_top',[(1.075,.112,.080,0,-.045),(1.22,.135,.103,0,-.045),(1.33,.143,.099,0,-.045)],ivory,base_upper,64,False)
so=basic.modifiers.new('Base lining','SOLIDIFY');so.thickness=.0018;apply(basic,so)
basic=loft('neutral_base_bottom',[(.88,.148,.10,0,-.045),(1.08,.115,.080,0,-.045)],ivory,base_lower,64,False)
so=basic.modifiers.new('Base lining','SOLIDIFY');so.thickness=.0018;apply(basic,so)
# Plinth remains outside the rotating actor.
bpy.ops.mesh.primitive_cylinder_add(vertices=80,radius=.27,depth=.012,location=(0,0,-.010));plinth=bpy.context.object;plinth.name='stage_plinth';plinth.data.materials.append(material('Warm grey base',(.38,.35,.31),.75));plinth.select_set(False);OBJECTS.append(plinth)
manifest={'schemaVersion':1,'avatarId':'reference-mannequin-v2','modelFile':'studio_avatar_v2.glb','representation':'reference_approximation','backView':'estimated_from_front_reference','personalBodyReconstruction':False,
 'referenceImage':'tools/stage-model/references/mannequin-reference.png','referenceSha256':hashlib.sha256((ROOT/'tools/stage-model/references/mannequin-reference.png').read_bytes()).hexdigest(),
 'avatarFeatures':['ivory_porcelain','adult_fashion_proportions','moulded_joint_seams','reference_long_black_wave','painted_reference_face'],
 'garmentConstruction':'independent_continuous_hollow_shells','fitting':'bounded_collision_relaxation_of_sculpted_rest_shapes','garments':[],
 'hairNodes':[h.name for h in hairs],'baseUpperNode':'base_upper','baseLowerNode':'base_lower'}
for item,g in garments.items():
 upper=item in ['sample-oatmeal-top','sample-yellow-cardigan','sample-black-collar-top']
 masks=[]  # Prepared shells fit around the complete mannequin; no missing-shoulder or wrist masking.
 audit=next(a for a in AUDIT if a['itemId']==item)
 manifest['garments'].append({'itemId':item,'nodeGroup':g.name,'slot':'upper' if upper else 'lower','hideBodyNodes':masks,'shell':audit})
 # Each garment is also delivered as a genuinely independent hollow GLB, without body or hair.
 bpy.ops.object.select_all(action='DESELECT')
 for o in [g,*g.children_recursive]:o.select_set(True)
 bpy.ops.export_scene.gltf(filepath=str(INDIVIDUAL/(item+'.glb')),export_format='GLB',use_selection=True,export_apply=True,export_yup=True,export_extras=True)
# Deliver the reference mannequin separately in the identical coordinate frame.
exclude=set()
for group_node in list(garments.values())+[base_upper,base_lower]+hairs[1:]+[body['parts']['body_feet']]:
 exclude.update([group_node,*group_node.children_recursive])
bpy.ops.object.select_all(action='DESELECT')
for o in OBJECTS:
 if o.name in bpy.data.objects and o not in exclude:o.select_set(True)
bpy.ops.export_scene.gltf(filepath=str(INDIVIDUAL.parent/'reference-mannequin-v2.glb'),export_format='GLB',use_selection=True,export_apply=True,export_yup=True,export_extras=True)

# Main runtime bundle uses the same stable item groups; no per-click network work.
bpy.ops.object.select_all(action='DESELECT')
for o in OBJECTS:
 if o.name in bpy.data.objects:o.select_set(True)
bpy.ops.export_scene.gltf(filepath=str(OUT/manifest['modelFile']),export_format='GLB',use_selection=True,export_apply=True,export_yup=True,export_extras=True)
manifest['modelSha256']=hashlib.sha256((OUT/manifest['modelFile']).read_bytes()).hexdigest()
(OUT/'stage-manifest-v2.pending.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n')
(WORK/'shell-audit.json').write_text(json.dumps(AUDIT,ensure_ascii=False,indent=2)+'\n')
for item,g in garments.items():hide_tree(g,item not in ['sample-oatmeal-top','sample-ivory-trousers'])
body['parts']['body_feet'].hide_render=True
hide_tree(base_upper,True);hide_tree(base_lower,True)
preview_scene(WORK,actor,prefix='outfit')
print('REFERENCE_MANNEQUIN_AND_EIGHT_HOLLOW_GARMENTS_COMPLETE',manifest['modelSha256'],flush=True)
