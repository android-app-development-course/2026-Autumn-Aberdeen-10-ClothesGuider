"""Validate the shipped GLB, manifest, geometry budget and role ownership (stdlib only)."""
import json, struct, hashlib
from pathlib import Path
ROOT=Path(__file__).resolve().parents[2]
D=ROOT/'tools/stage-model/legacy-assets'
manifest=json.loads((D/'stage-manifest.json').read_text())
data=(D/manifest['modelFile']).read_bytes()
magic,version,length=struct.unpack_from('<4sII',data)
assert (magic,version,length)==(b'glTF',2,len(data))
assert hashlib.sha256(data).hexdigest()==manifest['modelSha256']
chunk,kind=struct.unpack_from('<II',data,12);assert kind==0x4E4F534A
gltf=json.loads(data[20:20+chunk]);nodes=gltf['nodes'];meshes=gltf['meshes'];access=gltf['accessors']
named={n['name']:i for i,n in enumerate(nodes) if 'name' in n}
parents={c:i for i,n in enumerate(nodes) for c in n.get('children',[])}
root=named['avatar_root']
roles=[g['nodeGroup'] for g in manifest['garments']]+manifest['hairNodes']+['base_upper','base_lower']
assert len(manifest['garments'])==8 and len(set(g['itemId'] for g in manifest['garments']))==8
assert len(manifest['hairNodes'])==4
assert sum(g['slot']=='upper' for g in manifest['garments'])==3
assert sum(g['slot']=='lower' for g in manifest['garments'])==5
for role in roles:
    assert parents[named[role]]==root,role
for g in manifest['garments']:
    assert all(name in named for name in g['hideBodyNodes'])
def descendants(index):
    yield index
    for c in nodes[index].get('children',[]):yield from descendants(c)
def triangles(indices):
    return sum(access[p['indices']]['count']//3 for i in indices if 'mesh' in nodes[i] for p in meshes[nodes[i]['mesh']]['primitives'])
for role in roles:
    descendants_list=list(descendants(named[role]));assert triangles(descendants_list)>0,role
    bounds=[access[p['attributes']['POSITION']] for i in descendants_list if 'mesh' in nodes[i] for p in meshes[nodes[i]['mesh']]['primitives']]
    assert all(max(a['max'][k] for a in bounds)-min(a['min'][k] for a in bounds)>.02 for k in range(3)),role
checks=[]
role_children={i:r for r in roles for i in descendants(named[r])}
for top in [g for g in manifest['garments'] if g['slot']=='upper']:
    for bottom in [g for g in manifest['garments'] if g['slot']=='lower']:
        shown={top['nodeGroup'],bottom['nodeGroup'],manifest['hairNodes'][0]}
        hidden=set(top['hideBodyNodes']+bottom['hideBodyNodes']+['body_feet'])
        active=[i for i,n in enumerate(nodes) if (i not in role_children or role_children[i] in shown) and n.get('name') not in hidden]
        count=triangles(active);assert count<100000,count
        checks.append({'upperId':top['itemId'],'lowerId':bottom['itemId'],'visibleTriangles':count})
print(json.dumps({'sha256':manifest['modelSha256'],'bytes':len(data),'nodes':len(nodes),'meshes':len(meshes),'allPairs':checks},ensure_ascii=False,indent=2))
