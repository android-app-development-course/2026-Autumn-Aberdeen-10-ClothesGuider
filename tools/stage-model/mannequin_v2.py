"""Reference-proportioned adult display mannequin; genuine mesh, painted face, sculpted wave hair."""
import bpy, math
from pathlib import Path
from mathutils import Vector
from studio_geometry import *

def build(root,actor):
    vendor=root/'tools/stage-model/vendor/makehuman';vs=[];groups={};name=''
    for l in (vendor/'base.obj').read_text().splitlines():
        if l.startswith('v '):vs.append(Vector(tuple(map(float,l.split()[1:]))))
        elif l.startswith('g '):name=l[2:]
        elif l.startswith('f '):groups.setdefault(name,[]).append(tuple(int(s.split('/')[0])-1 for s in l.split()[1:]))
    for target in ['female-young.target','female-average.target']:
        for l in (vendor/target).read_text().splitlines():
            if l and not l.startswith('#'):
                a=l.split()
                if len(a)==4:vs[int(a[0])]+=Vector(tuple(map(float,a[1:])))
    faces=groups['body'];used={i for f in faces for i in f};lo=min(vs[i].y for i in used);hi=max(vs[i].y for i in used)
    unit=1.72/(hi-lo)
    def convert(v):return Vector((v.x*unit,-v.z*unit,(v.y-lo)*unit))
    def marker(n):
        ids={i for f in groups[n] for i in f};return sum((vs[i] for i in ids),Vector())/len(ids)
    shoulder={s:convert(marker('joint-'+('l' if s>0 else 'r')+'-shoulder')) for s in [-1,1]}
    z_knots=[(0,0),(.08,.08),(.48,.48),(.85,.88),(.98,1.04),(1.10,1.12),(1.24,1.27),(1.364,1.43),(1.455,1.49),(1.5,1.52),(1.6068,1.621),(1.7216,1.76)]
    def pose(v):
        q=convert(v);oz=q.z;side=1 if q.x>=0 else -1
        arm=max(0,min(1,(abs(q.x)+.4*q.z-.69)/.06)) if q.z<1.41 else 0
        sh=shoulder[side];theta=-side*math.radians(30)*arm;dx=q.x-sh.x;dz=q.z-sh.z
        q.x=sh.x+dx*math.cos(theta)-dz*math.sin(theta);q.z=sh.z+dx*math.sin(theta)+dz*math.cos(theta)
        if oz<.85:
            old=interpolate(oz,[(0,.18),(.10,.174),(.48,.144),(.85,.104)])
            new=interpolate(oz,[(0,.055),(.48,.060),(.85,.077)])
            original_x=abs(q.x)
            q.x=side*max(original_x*.35,new+(original_x-old)*.78)
            q.y=-.035+(q.y+.035)*.77
        elif oz<1.41:
            sx=interpolate(oz,[(.85,.80),(.98,.70),(1.10,.72),(1.24,.83),(1.41,.88)])
            q.x*=sx*(1-arm)+.92*arm
            torso_y=-.025+(q.y+.025)*.76
            t=max(0,min(1,(1.3-q.z)/.4));arm_y=-.02+(q.y+.02)*(1-.70*t)
            q.y=torso_y*(1-arm)+arm_y*arm
        else:
            q.x*=.93;q.y=-.03+(q.y+.03)*.85
            if 1.49<oz<1.56:q.x*=.92+.08*(oz-1.49)/.07
        q.z=interpolate(q.z,z_knots)
        return q
    points=[pose(v) for v in vs]
    # Smooth the moulded torso and remove anatomical surface creases, retaining the head/hands topology.
    adjacency={i:set() for i in used}
    for f in faces:
        for i,j in zip(f,f[1:]+f[:1]):adjacency[i].add(j);adjacency[j].add(i)
    for iteration in range(8):
        changed={}
        for i in used:
            q=points[i]
            if .83<q.z<1.36 and abs(q.x)<.16:
                average=sum((points[j] for j in adjacency[i]),Vector())/len(adjacency[i]);changed[i]=q.lerp(average,.45)
        for i,q in changed.items():points[i]=q
    # Rounded, featureless moulded bust, without nipple or skin detail.
    for i in used:
        q=points[i]
        if q.y<-.06 and 1.23<q.z<1.39:
            bump=sum(math.exp(-((q.x-side*.054)/.045)**2-((q.z-1.305)/.046)**2) for side in [-1,1])
            q.y-=.012*bump
    ivory=material('Warm ivory porcelain',(.69,.625,.54),.31)
    seam=material('Fine joint recess',(.30,.26,.22),.52)
    black=material('Soft black hair',(.012,.009,.008),.55)
    sheen=material('Black hair satin',(.025,.018,.014),.52)
    pearl=material('Pearl details',(.83,.80,.72),.20)
    silver=material('Hairpin silver',(.68,.66,.62),.24,.85)
    face=material('Reference face paint',(.69,.625,.54),.48)
    image=bpy.data.images.load(str(root/'tools/stage-model/textures/face-paint-source-v2.png'),check_existing=True)
    tex=face.node_tree.nodes.new('ShaderNodeTexImage');tex.image=image;tex.extension='EXTEND'
    face.node_tree.links.new(tex.outputs['Color'],face.node_tree.nodes['Principled BSDF'].inputs['Base Color'])
    fibers=bpy.data.images.load(str(root/'tools/stage-model/textures/hair-fibers-source-v2.png'),check_existing=True)
    for hair_mat in [black,sheen]:
        node=hair_mat.node_tree.nodes.new('ShaderNodeTexImage');node.image=fibers;node.extension='REPEAT'
        hair_mat.node_tree.links.new(node.outputs['Color'],hair_mat.node_tree.nodes['Principled BSDF'].inputs['Base Color'])
    def center(f):return sum((points[i] for i in f),Vector())/len(f)
    collision=mesh('mannequin_collision',points,faces,ivory,register=False)
    collision.hide_render=True;collision.modifiers.new('Garment collision','COLLISION');collision.collision.thickness_outer=.0025
    normals=[v.normal.copy() for v in collision.data.vertices]
    def subset(n,fs,mat,parent=actor):
        ids=sorted({i for f in fs for i in f});index={old:new for new,old in enumerate(ids)}
        o=mesh(n,[points[i] for i in ids],[tuple(index[i] for i in f) for f in fs],mat,parent)
        o.data.normals_split_custom_set_from_vertices([normals[i] for i in ids]);return o
    parts={n:[] for n in ['body_visible','body_shoulders','body_covered_torso','body_covered_pelvis','body_upper_arms','body_forearms','body_wrists','body_legs','body_feet']}
    face_fs=[]
    for f in faces:
        c=center(f);original=sum((convert(vs[i]) for i in f),Vector())/len(f)
        arm=max(0,min(1,(abs(original.x)+.4*original.z-.69)/.06)) if original.z<1.41 else 0
        region='body_visible'
        if c.z<.11:region='body_feet'
        elif arm>.6 and c.z<1.43:
            region='body_shoulders' if c.z>1.36 else ('body_upper_arms' if c.z>1.18 else ('body_forearms' if c.z>1.045 else 'body_wrists'))
        elif c.z<.86:region='body_legs'
        elif .86<=c.z<1.08:region='body_covered_pelvis'
        elif 1.08<=c.z<1.39 and abs(c.x)<.16:region='body_covered_torso'
        if c.z>1.499 and c.y<-.045 and abs(c.x)<.086:face_fs.append(f)
        else:parts[region].append(f)
    part_objects={n:subset(n,fs,ivory) for n,fs in parts.items()}
    project_face_uv(subset('painted_face',face_fs,face),face)
    for tag in ['l','r']:
        e=pose(marker('joint-'+tag+'-eye'));e.y-=.002
        white=material('Porcelain sclera '+tag,(.80,.77,.70),.22)
        iris=material('Dark brown iris '+tag,(.022,.012,.008),.24)
        pupil=material('Pupil '+tag,(.0015,.0012,.0011),.16)
        sphere('eye_'+tag,e,(.0117,.0108,.0080),white,actor)
        sphere('iris_'+tag,(e.x,e.y-.0105,e.z),(.0057,.0013,.0057),iris,actor,28,16)
        sphere('pupil_'+tag,(e.x,e.y-.0117,e.z),(.0029,.00045,.0029),pupil,actor,24,12)
        # Joint lines follow the moulded arm surface exactly.
        from mathutils.bvhtree import BVHTree
        bvh=BVHTree.FromPolygons(points,faces,all_triangles=False)
        for joint_name in ['elbow','hand']:
            p=pose(marker('joint-'+tag+'-'+joint_name))
            if joint_name=='hand':p.z+=.035;p.y+=.002
            coords=[]
            for k in range(65):
                a=k*math.tau/64;direction=Vector((math.cos(a),math.sin(a),0))
                hit,n,_,distance=bvh.ray_cast(p,direction,.07)
                if hit is not None:coords.append(hit+n*.00045)
            owner=part_objects['body_upper_arms' if joint_name=='elbow' else 'body_wrists']
            if len(coords)>30:line('moulded_joint_'+tag+'_'+joint_name,coords,.00060,seam,owner,resolution=1,bevel_resolution=0)
        ear=Vector((.081 if tag=='l' else -.081,-.037,1.592))
        sphere('pearl_'+tag,ear,(.0045,.0045,.0045),pearl,actor,20,12)
    # Seam of the moulded waist, visible only when uncovered.
    waist=[]
    for k in range(81):
        a=k*math.tau/80;start=Vector((0,-.04,1.075));direction=Vector((math.cos(a),math.sin(a),0))
        hit,n,_,_=bvh.ray_cast(start,direction,.25)
        if hit is not None:waist.append(hit+n*.0005)
    if len(waist)>50:line('moulded_waist_joint',waist,.00055,seam,part_objects['body_covered_pelvis'],resolution=1,bevel_resolution=0)
    # Closed featureless mannequin feet, replacing the old visible toe shapes.
    for side in [-1,1]:
        verts=[];polys=[];rings=[(.005,.031,.072,-.045),(.02,.034,.076,-.046),(.045,.031,.064,-.036),(.075,.026,.037,-.020),(.113,.023,.028,-.015)]
        for z,rx,ry,cy in rings:
            for j in range(40):a=j*math.tau/40;verts.append((side*.055+rx*math.sin(a),cy-ry*math.cos(a),z))
        for k in range(len(rings)-1):
            for j in range(40):a=k*40+j;b=k*40+(j+1)%40;polys.append((a,b,b+40,a+40))
        polys.extend([tuple(reversed(range(40))),tuple(range((len(rings)-1)*40,len(rings)*40))])
        foot=mesh('porcelain_foot_'+str(side),verts,polys,ivory,actor);recalculate(foot)
        sub=foot.modifiers.new('Smooth moulded foot','SUBSURF');sub.levels=1;apply(foot,sub)
    joints={n:pose(marker(n)) for n in groups if n.startswith('joint-')}
    return {'points':points,'faces':faces,'parts':part_objects,'joints':joints,'collision':collision,'ivory':ivory,'black':black,'sheen':sheen,'face':face,'silver':silver,'pearl':pearl,'center':center}


def make_hair(actor,body,style,key):
    g=group(key,actor);black=body['black'];sheen=body['sheen']
    # One continuous scalp-to-length surface avoids a visible cap/length seam.
    def end_phi(a):return 1.10+.90*(1-math.cos(a))/2
    cy=-.033;cz=1.661;rx=.090;ry=.113;rz=.117
    if style=='bun':
        sphere('high_bun',(0,.012,1.798),(.046,.043,.047),black,g);length=.14
    else:length=.22 if style=='bob' else .43
    vs=[];fs=[];n=96;m=40
    for k in range(m):
        t=k/(m-1)
        for j in range(n):
            a=j*math.tau/n
            # Forehead boundary remains high; sides and back continue into long hair.
            w=max(0,min(1,(.65-math.cos(a))/.65));w=w*w*(3-2*w)
            split=.43+.57*(1-w)
            edge=end_phi(a)
            if t<=split:
                phi=.012+(edge-.012)*t/split
                x=rx*math.sin(phi)*math.sin(a);y=cy-ry*math.sin(phi)*math.cos(a);z=cz+rz*math.cos(phi)
            else:
                u=(t-split)/(1-split)
                sx=rx*math.sin(edge)*math.sin(a);sy=cy-ry*math.sin(edge)*math.cos(a);sz=cz+rz*math.cos(edge)
                wave=(.007 if style=='wave' else .002)*math.sin(u*math.tau*1.7+a*5)*math.sin(u*math.pi/2)
                radius=.090+.008*math.sin(u*math.pi)+wave
                x=sx*(1-u)+radius*math.sin(a)*u
                y=sy*(1-u)+(cy-(ry+.006*math.sin(u*math.pi)+wave)*math.cos(a))*u-.040*u*max(0,math.cos(a))
                z=sz*(1-u)+(1.64-length+.018*math.sin(3*a))*u
                ridge=.0010*math.sin(a*70+u*5)*math.sin(u*math.pi/2)
                x+=ridge*math.sin(a);y-=ridge*math.cos(a)
            vs.append((x,y,z))
    for k in range(m-1):
        for j in range(n):a=k*n+j;b=k*n+(j+1)%n;fs.append((a,b,b+n,a+n))
    coif=mesh('continuous_silk_coif',vs,fs,black,g);recalculate(coif)
    uv=coif.data.uv_layers.new(name='Hair flow')
    for poly in coif.data.polygons:
        us=[(coif.data.loops[li].vertex_index%n)/n*4 for li in poly.loop_indices]
        seam=max(us)-min(us)>2
        for li,u in zip(poly.loop_indices,us):
            vi=coif.data.loops[li].vertex_index
            uv.data[li].uv=(u+4 if seam and u<2 else u,1-(vi//n)/(m-1))
    so=coif.modifiers.new('Soft hair volume','SOLIDIFY');so.thickness=.007;so.offset=0;apply(coif,so)
    # Broad, flat front tresses frame the face and follow an S curve onto the chest.
    for side in [-1,1]:
        for layer in range((8 if side<0 else 3) if style=='wave' else (4 if style=='curtain' else 2)):
            nodes=[Vector((side*(.005+layer*.003),-.071,1.773)),Vector((side*(.038+layer*.003),-.132,1.727)),Vector((side*(.078+layer*.003),-.144,1.656)),Vector((side*(.089+layer*.004),-.130,1.57))]
            if style=='curtain' or (style=='wave' and side<0):
                nodes.extend([Vector((side*(.103+layer*.005),-.145-layer*.001,1.47)),Vector((side*(.120+layer*.005),-.147,1.36)),Vector((side*(.096+layer*.005),-.140,1.245+layer*.012))])
            verts=[];faces=[];sections=44;radial=8
            for k in range(sections):
                t=k/(sections-1);u=t*(len(nodes)-1);idx=min(len(nodes)-2,int(u));f=u-idx
                p0=nodes[max(0,idx-1)];p1=nodes[idx];p2=nodes[idx+1];p3=nodes[min(len(nodes)-1,idx+2)]
                q=.5*((2*p1)+(-p0+p2)*f+(2*p0-5*p1+4*p2-p3)*f*f+(-p0+3*p1-3*p2+p3)*f*f*f)
                if style=='wave' and t>.45:
                    phase=(t-.45)*math.tau*2.2+layer*.24
                    q.x+=side*(.012+layer*.001)*math.sin(phase);q.y-=.009*math.sin(phase+.5)
                width=(.016 if style=='wave' else .012)*(math.sin(math.pi*t)**.45)+.0004;depth=.0035*(1-t**6)+.0003
                for j in range(radial):a=j*math.tau/radial;verts.append((q.x+width*math.cos(a),q.y+depth*math.sin(a)-layer*.001,q.z))
            for k in range(sections-1):
                for j in range(radial):a=k*radial+j;b=k*radial+(j+1)%radial;faces.append((a,b,b+radial,a+radial))
            faces.extend([tuple(reversed(range(radial))),tuple(range((sections-1)*radial,sections*radial))])
            strand=mesh('front_wave_'+str(side)+'_'+str(layer),verts,faces,sheen if layer==0 else black,g);recalculate(strand)
            uv=strand.data.uv_layers.new(name='Strand flow')
            for poly in strand.data.polygons:
                for li in poly.loop_indices:
                    vi=strand.data.loops[li].vertex_index;uv.data[li].uv=((vi%radial)/radial,1-(vi//radial)/(sections-1))
    if style=='wave':
        for offset in [0,.004]:line('silver_barrette',[(.087+offset,-.116,1.711),(.091+offset,-.125,1.679)],.0010,body['silver'],g)
        for z in [1.683,1.691,1.699,1.707]:sphere('barrette_pearl',(.095,-.127,z),(.0016,.0016,.0016),body['pearl'],g,12,8)
    return g
