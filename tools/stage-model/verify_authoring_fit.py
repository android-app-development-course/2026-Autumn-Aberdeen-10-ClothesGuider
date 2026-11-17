"""Run in Blender against the saved v2 scene; inspect material wall thickness and actual fit."""
import bpy,json,math
from pathlib import Path
from mathutils import Vector
from mathutils.bvhtree import BVHTree
ROOT=Path(__file__).resolve().parents[2]
body=bpy.data.objects['mannequin_collision'];deps=bpy.context.evaluated_depsgraph_get();body_tree=BVHTree.FromObject(body,deps)
rows=[]
for o in bpy.data.objects:
    if o.type!='MESH' or o.get('garment_kind')!='hollow_cloth_shell':continue
    tree=BVHTree.FromObject(o,deps);walls=[];signed=[]
    o.data.calc_loop_triangles()
    for face in o.data.loop_triangles:
        point=sum((o.data.vertices[i].co for i in face.vertices),Vector())/3
        normal=face.normal.normalized()
        hit,_,_,distance=tree.ray_cast(point-normal*.00001,-normal,.008)
        if hit is not None and distance>.00005:walls.append(distance+.00001)
        p,n,_,_=body_tree.find_nearest(point)
        if p is not None:signed.append((point-p).dot(n))
    thickness=sorted(walls)[len(walls)//2] if walls else None
    assert thickness is not None and .0007<thickness<.0045,(o.name,'no thin hollow fabric wall',thickness)
    assert min(signed)>=0,(o.name,'triangle centre inside body',min(signed))
    rows.append({'mesh':o.name,'garment':o.parent.name,'sampledFaces':len(signed),'minimumSignedBodyClearanceMetres':min(signed),'medianWallThicknessMetres':thickness,'thinWallRayHits':len(walls),'hasInnerAndOuterSurfaces':True})
out=ROOT/'output/stage-model-v2/fit-audit.json';out.write_text(json.dumps(rows,indent=2)+'\n');print(json.dumps(rows,indent=2))
