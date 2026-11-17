"""Independent exported-GLB topology audit, including UV seam welding and hollow-shell genus."""
import json,struct,hashlib,collections
from pathlib import Path
ROOT=Path(__file__).resolve().parents[2]
FMT={5121:'B',5123:'H',5125:'I',5126:'f'}
COUNTS={'SCALAR':1,'VEC2':2,'VEC3':3,'VEC4':4}
def glb(path):
    d=path.read_bytes();assert struct.unpack_from('<4sII',d)==(b'glTF',2,len(d))
    size,kind=struct.unpack_from('<II',d,12);assert kind==0x4e4f534a
    j=json.loads(d[20:20+size]);off=20+size;n,kind=struct.unpack_from('<II',d,off);assert kind==0x004e4942
    return j,d[off+8:off+8+n],d

def accessor(j,b,idx):
    a=j['accessors'][idx];v=j['bufferViews'][a['bufferView']];fmt='<'+FMT[a['componentType']]*COUNTS[a['type']]
    stride=v.get('byteStride',struct.calcsize(fmt));start=v.get('byteOffset',0)+a.get('byteOffset',0)
    return [struct.unpack_from(fmt,b,start+i*stride) for i in range(a['count'])]

report=[]
for path in sorted((ROOT/'dist/stage-models/garments').glob('*.glb')):
    j,b,raw=glb(path)
    assert not any(n.get('name','').startswith(('body_','painted_','eye_','continuous_silk_')) and 'mesh' in n for n in j['nodes']),path
    nodes=[n for n in j['nodes'] if n.get('extras',{}).get('garment_kind')=='hollow_cloth_shell']
    assert len(nodes)==1,(path,'missing independently inspectable shell metadata')
    node=nodes[0];edges=collections.Counter();triangles=[];ids={};positions=[]
    for p in j['meshes'][node['mesh']]['primitives']:
        vv=accessor(j,b,p['attributes']['POSITION']);ii=[n[0] for n in accessor(j,b,p['indices'])]
        for k in range(0,len(ii),3):
            face=[]
            for index in ii[k:k+3]:
                q=vv[index]
                if q not in ids:ids[q]=len(ids);positions.append(q)
                face.append(ids[q])
            assert len(set(face))==3,(path,'collapsed triangle')
            triangles.append(tuple(face))
            for a,c in zip(face,face[1:]+face[:1]):edges[tuple(sorted((a,c)))]+=1
    bad=[(e,n) for e,n in edges.items() if n!=2]
    assert not bad,(path,'nonmanifold exported surface',len(bad),bad[:3])
    links=collections.defaultdict(set)
    for a,c in edges:links[a].add(c);links[c].add(a)
    unseen=set(links);components=0
    while unseen:
        components+=1;stack=[unseen.pop()]
        while stack:
            a=stack.pop()
            for c in links[a]:
                if c in unseen:unseen.remove(c);stack.append(c)
    assert components==1,(path,'detached primary fabric components',components)
    euler=len(positions)-len(edges)+len(triangles)
    openings=node['extras']['opening_count'];expected=2-2*(openings-1)
    assert euler==expected,(path,'not the required hollow port topology',euler,expected)
    report.append({'itemId':path.stem,'sha256':hashlib.sha256(raw).hexdigest(),'bytes':len(raw),'trianglesPrimaryShell':len(triangles),'weldedVertices':len(positions),'edgeIncidenceTwo':True,'connectedComponents':components,'eulerCharacteristic':euler,'shellGenus':(2-euler)//2,'clothOpenings':openings,'wallThicknessMetres':node['extras']['wall_thickness_m']})
assert len(report)==8
print(json.dumps(report,indent=2))
