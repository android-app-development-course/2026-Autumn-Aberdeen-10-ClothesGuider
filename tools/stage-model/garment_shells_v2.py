"""Continuous hollow garment construction: joined outer surface, openings, offline drape and inner shell."""
import bpy,bmesh,math,json
from mathutils import Vector
from mathutils.bvhtree import BVHTree
from studio_geometry import *

SHELLS={};AUDIT=[]

def loft(name,rings,mat,parent,segments=64,close=True,wrinkles=0):
    vs=[];fs=[]
    # Rings: (z, rx, ry, center_x, center_y). Ellipse is the outer cloth surface, not body topology.
    for k,(z,rx,ry,cx,cy) in enumerate(rings):
        t=k/(len(rings)-1)
        for j in range(segments):
            a=j*math.tau/segments
            fold=wrinkles*math.sin(a*8+t*3)*math.sin(math.pi*t)
            vs.append((cx+(rx+fold)*math.sin(a),cy-(ry+fold)*math.cos(a),z))
    for k in range(len(rings)-1):
        for j in range(segments):a=k*segments+j;b=k*segments+(j+1)%segments;fs.append((a,b,b+segments,a+segments))
    if close:fs.extend([tuple(reversed(range(segments))),tuple(range((len(rings)-1)*segments,len(rings)*segments))])
    o=mesh(name,vs,fs,mat,parent);recalculate(o);return o

def sleeve(name,body,side,mat,parent,short=False):
    tag='l' if side>0 else 'r';sh=body['joints']['joint-'+tag+'-shoulder'];el=body['joints']['joint-'+tag+'-elbow'];hand=body['joints']['joint-'+tag+'-hand']
    end=el.lerp(hand,.20 if short else .90)
    start=sh+Vector((-side*.008,0,.014));control=2*el-.5*(start+end)
    # For a short sleeve, use the upper-arm direction rather than bending the whole arm into the short distance.
    if short:control=start.lerp(end,.5)
    vs=[];fs=[];n=40;m=25
    for k in range(m):
        t=k/(m-1);c=(1-t)**2*start+2*(1-t)*t*control+t*t*end
        tangent=(2*(1-t)*(control-start)+2*t*(end-control)).normalized();u=Vector((0,1,0));v=tangent.cross(u).normalized()
        radius=(.050*(1-t)+(.034 if short else .026)*t)
        radius+=.0025*math.sin(t*math.tau*3)*(math.sin(math.pi*t)**2)
        for j in range(n):a=j*math.tau/n;vs.append(c+u*(radius*math.cos(a))+v*(radius*math.sin(a)))
    for k in range(m-1):
        for j in range(n):a=k*n+j;b=k*n+(j+1)%n;fs.append((a,b,b+n,a+n))
    fs.extend([tuple(reversed(range(n))),tuple(range((m-1)*n,m*n))])
    o=mesh(name,vs,fs,mat,parent);recalculate(o)
    return o,end,(end-start).normalized()

def union_surface(name,objects,parent):
    bpy.ops.object.select_all(action='DESELECT')
    for other in objects[1:]:
        if other in OBJECTS:OBJECTS.remove(other)
    for o in objects:o.select_set(True)
    bpy.context.view_layer.objects.active=objects[0];bpy.ops.object.join();o=bpy.context.object;o.name=name
    rem=o.modifiers.new('Sew body and sleeve panels','REMESH');rem.mode='VOXEL';rem.voxel_size=.004;rem.use_smooth_shade=True;apply(o,rem)
    sm=o.modifiers.new('Relax sewn panels','SMOOTH');sm.factor=.65;sm.iterations=15;apply(o,sm)
    dec=o.modifiers.new('Mobile surface topology','DECIMATE');o.data.calc_loop_triangles();dec.ratio=min(1,(8000 if 'pants' in name else 6000)/max(1,len(o.data.loop_triangles)));apply(o,dec)
    recalculate(o);return o

def open_surface(o,remove):
    bm=bmesh.new();bm.from_mesh(o.data)
    selected=[f for f in bm.faces if remove(f.calc_center_median())]
    bmesh.ops.delete(bm,geom=selected,context='FACES');bmesh.ops.remove_doubles(bm,verts=list(bm.verts),dist=.00001)
    bmesh.ops.recalc_face_normals(bm,faces=list(bm.faces));bm.to_mesh(o.data);bm.free();o.data.update()

def trim_plane(o,co,normal,local_seed=None):
    bm=bmesh.new();bm.from_mesh(o.data);co=Vector(co);normal=Vector(normal).normalized()
    all_geom=list(bm.verts)+list(bm.edges)+list(bm.faces)
    bmesh.ops.bisect_plane(bm,geom=all_geom,dist=.000001,plane_co=co,plane_no=normal,
        clear_outer=local_seed is None,clear_inner=False)
    if local_seed is not None:
        seed=Vector(local_seed)
        candidates=[f for f in bm.faces if (f.calc_center_median()-co).dot(normal)>.000001 and (f.calc_center_median()-seed).length<.08]
        if candidates:
            first=min(candidates,key=lambda f:(f.calc_center_median()-seed).length)
            stack=[first];selected={first}
            while stack:
                f=stack.pop()
                for e in f.edges:
                    for n in e.link_faces:
                        if n not in selected and all((v.co-co).dot(normal)>=-.000001 for v in n.verts) and (n.calc_center_median()-co).dot(normal)>.000001:
                            selected.add(n);stack.append(n)
            bmesh.ops.delete(bm,geom=list(selected),context='FACES')
    bmesh.ops.recalc_face_normals(bm,faces=list(bm.faces));bm.to_mesh(o.data);bm.free();o.data.update()

def settle(o,body,kind,frames=28):
    """Fit an independently cut rest shape with bounded, collision-constrained relaxation.
    This is a static authored drape, not a claimed real-time or predictive cloth simulation.
    """
    margin=.008 if kind=='top' else .006
    deps=bpy.context.evaluated_depsgraph_get();bvh=BVHTree.FromObject(body['collision'],deps)
    for iteration in range(8):
        for v in o.data.vertices:
            nearest=bvh.find_nearest(v.co)
            if nearest[0] is None:continue
            p,n,_,distance=nearest
            signed=(v.co-p).dot(n)
            if signed<.0045:
                v.co=p+n*.0045
        o.data.update()
    # Preserve the cut's rest silhouette; relax only tiny voxel/seam noise, then enforce clearance.
    sm=o.modifiers.new('Relax fabric panel seams','SMOOTH');sm.factor=.22;sm.iterations=2;apply(o,sm)
    for v in o.data.vertices:
        nearest=bvh.find_nearest(v.co)
        if nearest[0] is not None:
            p,n,_,_=nearest
            if (v.co-p).dot(n)<.004:v.co=p+n*.004
    # The actual triangle interiors must also clear the body, not only their vertices.
    o.data.calc_loop_triangles();triangles=[tuple(t.vertices) for t in o.data.loop_triangles]
    for iteration in range(14):
        deltas={};counts={}
        for tri in triangles:
            q=sum((o.data.vertices[i].co for i in tri),Vector())/3
            nearest=bvh.find_nearest(q)
            if nearest[0] is None:continue
            p,n,_,_=nearest;gap=(q-p).dot(n)
            if gap<margin:
                shift=n*min(.007,margin-gap)
                for i in tri:deltas[i]=deltas.get(i,Vector())+shift;counts[i]=counts.get(i,0)+1
        if not deltas:break
        for i,delta in deltas.items():o.data.vertices[i].co+=delta/counts[i]*.85
        for v in o.data.vertices:
            nearest=bvh.find_nearest(v.co)
            if nearest[0] is not None:
                p,n,_,_=nearest
                if (v.co-p).dot(n)<margin:v.co=p+n*margin
        o.data.update()
    o.data.update();recalculate(o)
    return o


def finish(o,item,thickness=.0022):
    # Capture actual openings before Solidify. A closed solid blob cannot pass this check.
    bm=bmesh.new();bm.from_mesh(o.data)
    bmesh.ops.remove_doubles(bm,verts=list(bm.verts),dist=.000001)
    bmesh.ops.dissolve_degenerate(bm,edges=list(bm.edges),dist=.000001)
    bm.to_mesh(o.data)
    boundary=[e for e in bm.edges if e.is_boundary]
    groups=[];remaining=set(boundary)
    while remaining:
        seed=remaining.pop();stack=[seed];component={seed}
        while stack:
            e=stack.pop()
            for v in e.verts:
                for n in v.link_edges:
                    if n in remaining:remaining.remove(n);component.add(n);stack.append(n)
        groups.append(component)
    tiny=[component for component in groups if sum(e.calc_length() for e in component)<.025]
    for component in tiny:bmesh.ops.holes_fill(bm,edges=list(component),sides=0)
    if tiny:
        bm.to_mesh(o.data);bm.free();return finish(o,item,thickness)
    opening_info=[{'edges':len(component),'perimeter':sum(e.calc_length() for e in component),'center':tuple(sum((v.co for e in component for v in e.verts),Vector())/(2*len(component)))} for component in groups]
    print('OPENINGS',item,opening_info,flush=True)
    opening_count=len(groups);bm.free()
    expected=3 if item in ['sample-ivory-trousers','sample-lace-jeans'] else (4 if item in ['sample-oatmeal-top','sample-yellow-cardigan','sample-black-collar-top'] else 2)
    assert opening_count==expected,(item,'incorrect garment openings',opening_count,expected)
    assert all(abs(v.co.x)<.35 and abs(v.co.y)<.30 and -.02<v.co.z<1.55 for v in o.data.vertices),(item,'unstable or misplaced cloth')
    solid=o.modifiers.new('Inner and outer cloth walls','SOLIDIFY');solid.thickness=thickness;solid.offset=-1;solid.use_even_offset=False;solid.thickness_clamp=1.0;solid.use_rim=True;apply(o,solid)
    recalculate(o)
    bm=bmesh.new();bm.from_mesh(o.data)
    bmesh.ops.remove_doubles(bm,verts=list(bm.verts),dist=.0000002)
    bmesh.ops.dissolve_degenerate(bm,edges=list(bm.edges),dist=.0000002)
    bm.to_mesh(o.data)
    bad=sum(not e.is_manifold for e in bm.edges);volume=abs(bm.calc_volume(signed=True));bm.free()
    assert bad==0,(item,'unsewn shell edges',bad)
    assert volume>0,(item,'missing thickness')
    assert all(abs(v.co.x)<.35 and abs(v.co.y)<.30 and -.02<v.co.z<1.55 for v in o.data.vertices),(item,'unstable wall offsets')
    o['garment_kind']='hollow_cloth_shell';o['wall_thickness_m']=thickness;o['opening_count']=opening_count
    o['body_topology_copied']=False;o['drape']='sculpted_rest_shape_with_collision_fit'
    SHELLS[item]=o
    AUDIT.append({'itemId':item,'outerOpeningLoops':opening_count,'wallThicknessMetres':thickness,'manifoldSolidShell':bad==0,'materialVolume':volume,'bodyTopologyCopied':False,'fitMethod':'independent_rest_shape_with_bounded_collision_relaxation'})
    return o

def front_point(o,x,z,clearance=.0015):
    bvh=BVHTree.FromObject(o,bpy.context.evaluated_depsgraph_get())
    hit,n,_,_=bvh.ray_cast(Vector((x,-.5,z)),Vector((0,1,0)),1)
    return hit+n*clearance if hit is not None else Vector((x,-.12,z))

def fitted_belt(name,parent,z,cloth,mat,width=.014):
    bvh=BVHTree.FromObject(cloth,bpy.context.evaluated_depsgraph_get());vs=[];fs=[];n=80
    for zz in [z-width/2,z+width/2]:
        for j in range(n):
            a=j*math.tau/n;start=Vector((0,-.045,zz));direction=Vector((math.sin(a),-math.cos(a),0))
            hit,normal,_,_=bvh.ray_cast(start,direction,.3)
            if hit is None:
                for offset in [.002,.004,.006,.008,.010,.012]:
                    trial=start-Vector((0,0,offset));hit,normal,_,_=bvh.ray_cast(trial,direction,.3)
                    if hit is not None:break
            assert hit is not None,(name,'belt edge is outside the clothing shell',zz,j)
            vs.append(hit+direction*.004)
    for j in range(n):fs.append((j,(j+1)%n,(j+1)%n+n,j+n))
    o=mesh(name,vs,fs,mat,parent);so=o.modifiers.new('Soft belt thickness','SOLIDIFY');so.thickness=.0012;apply(o,so);return o


def belt(name,parent,z,rx,ry,mat,cy=-.025,width=.018):
    o=loft(name,[(z-width/2,rx,ry,0,cy),(z+width/2,rx,ry,0,cy)],mat,parent,64,False)
    m=o.modifiers.new('Belt leather thickness','SOLIDIFY');m.thickness=.002;apply(o,m)
    return o

def build_top(item,kind,body,actor,mat,detail):
    g=group(item.replace('sample-','garment_').replace('-','_'),actor)
    # Shared fit block preserves shoulder/waist positions; individual cut and ease are distinct.
    profiles=[(1.045,.122,.087),(1.10,.125,.089),(1.20,.139,.102),(1.30,.153,.106),(1.38,.154,.085),(1.43,.141,.069),(1.465,.041,.045)]
    if kind=='black':profiles=[(z,rx*.96,ry*.96) for z,rx,ry in profiles]
    rings=[]
    for k in range(37):
        z=1.045+(1.465-1.045)*k/36
        rx=interpolate(z,[(z,rx) for z,rx,ry in profiles]);ry=interpolate(z,[(z,ry) for z,rx,ry in profiles])
        rings.append((z,rx,ry,0,-.045))
    torso=loft('sewn_torso',rings,mat,g,72,True,.0028 if kind!='black' else .0015)
    sleeves=[];cuts=[]
    for side in [-1,1]:
        o,end,axis=sleeve('sewn_sleeve_'+str(side),body,side,mat,g,kind=='black');sleeves.append(o);cuts.append((end,axis))
    fabric=union_surface('cloth_shell', [torso]+sleeves,g)
    def trim():
        trim_plane(fabric,(0,0,1.049),(0,0,-1))
        trim_plane(fabric,(0,0,1.397),(.12,0,1)) if kind=='asymmetric' else trim_plane(fabric,(0,0,1.459),(0,0,1),(0,-.045,1.465))
        for end,axis in cuts:trim_plane(fabric,end-axis*.004,axis,end)
    trim();settle(fabric,body,'top',24)
    # Sculpt gathered diagonal fabric folds while preserving the independent cut.
    for v in fabric.data.vertices:
        q=v.co
        if q.y<-.075 and 1.055<q.z<1.34:
            fade=math.sin(math.pi*(q.z-1.055)/.285)**2
            q.y-=.0038*math.sin(q.z*68+q.x*24)*fade
            cinch=math.exp(-((q.z-1.078)/.020)**2)
            q.x*=1-.045*cinch;q.y=-.045+(q.y+.045)*(1-.045*cinch)
    settle(fabric,body,'top',24)
    finish(fabric,item,.0026 if kind!='black' else .0018)
    ivory=detail['ivory'];leather=detail['leather'];gold=detail['gold']
    if kind=='asymmetric':
        fitted_belt('soft_waist_tie',g,1.078,fabric,leather,width=.014)
        line('tie_end',[front_point(fabric,.025,1.075,.006),front_point(fabric,.075,1.06,.009),front_point(fabric,.12,1.05,.007)],.0025,leather,g)
        sphere('tie_buckle',front_point(fabric,.020,1.078,.006),(.006,.002,.005),gold,g,16,10)
    else:
        for side in [-1,1]:
            collar=mesh('folded_collar_'+str(side),[(side*.012,-.07,1.46),(side*.075,-.091,1.415),(side*.040,-.145,1.359),(side*.007,-.11,1.423)],[(0,1,2,3)],ivory if kind=='cardigan' else detail['stripe'],g)
            for v in collar.data.vertices:
                if v.co.z<1.455:v.co=front_point(fabric,v.co.x,v.co.z,.003)
            s=collar.modifiers.new('Collar fold thickness','SOLIDIFY');s.thickness=.0018;apply(collar,s)
        for z in [1.085,1.14,1.195,1.25,1.30]:sphere('placket_button',front_point(fabric,0,z,.003),(.004,.002,.004),ivory,g,16,10)
        if kind=='cardigan':
            tie=mesh('striped_tie',[(-.009,-.111,1.433),(.009,-.111,1.433),(.017,-.146,1.19),(0,-.147,1.17),(-.017,-.146,1.19)],[(0,1,2,3,4)],detail['tie'],g)
            for v in tie.data.vertices:v.co=front_point(fabric,v.co.x,v.co.z,.005)
            so=tie.modifiers.new('Tie thickness','SOLIDIFY');so.thickness=.0015;apply(tie,so)
            for z in [1.21+i*.021 for i in range(10)]:line('tie_stripe',[front_point(fabric,-.012,z,.007),front_point(fabric,.012,z+.003,.007)],.00065,ivory,g)
    return g


def build_pants(item,body,actor,mat,detail,denim=False):
    g=group(item.replace('sample-','garment_').replace('-','_'),actor)
    hip_profiles=[(.805,.126,.026),(.85,.148,.060),(.93,.154,.098),(.99,.143,.094),(1.08,.119,.078)]
    rings=[]
    for k in range(25):
        z=.805+.275*k/24;rings.append((z,interpolate(z,[(z,x) for z,x,y in hip_profiles]),interpolate(z,[(z,y) for z,x,y in hip_profiles]),0,-.050))
    hip=loft('sewn_hip_panels',rings,mat,g,72,True,.001)
    legs=[]
    for side in [-1,1]:
        rings=[]
        for k in range(33):
            t=k/32;z=.058+.925*t
            cx=side*(.075+.004*t)
            rx=.066+.012*t;ry=.076+.023*t
            rings.append((z,rx,ry,cx,-.040))
        legs.append(loft('cut_leg_panel_'+str(side),rings,mat,g,56,True,.0025))
    fabric=union_surface('continuous_pants_shell',[hip]+legs,g)
    def trim():
        trim_plane(fabric,(0,0,1.076),(0,0,1));trim_plane(fabric,(0,0,.063),(0,0,-1))
    trim();settle(fabric,body,'bottom',30);finish(fabric,item,.0017 if denim else .0020)
    fitted_belt('waistband',g,1.065,fabric,mat,width=.018)
    sphere('waist_button',front_point(fabric,0,1.069,.003),(.004,.002,.004),detail['gold'],g,16,10)
    for side in [-1,1]:
        line('pocket_stitch',[front_point(fabric,side*.020,1.06),front_point(fabric,side*.060,1.017),front_point(fabric,side*.113,1.025)],.0008,detail['stitch'],g)
    line('front_fly_seam',[front_point(fabric,.004,z,.001) for z in [1.062,1.02,.97,.92,.88]],.00045,detail['stitch'],g)
    if denim:
        for side in [-1,1]:
            vs=[];fs=[]
            for k in range(29):
                t=k/28;x=side*(.036+.021*math.sin(t*2)+.008*t);z=1.073-.36*t;y=front_point(fabric,x,z,.005+.005*t).y;w=.007*(1-.35*t)
                vs.extend([(x-w,y,z),(x+w,y,z)])
                if k:fs.append((2*k-2,2*k-1,2*k+1,2*k))
            ribbon=mesh('lace_tie',vs,fs,detail['ivory'],g);solid=ribbon.modifiers.new('Lace thickness','SOLIDIFY');solid.thickness=.001;apply(ribbon,solid)
    return g

def build_skirt(item,kind,body,actor,mat,detail):
    g=group(item.replace('sample-','garment_').replace('-','_'),actor)
    count=96 if kind!='pleated' else 144;rows=25;vs=[];fs=[]
    for k in range(rows):
        t=k/(rows-1)
        for j in range(count):
            a=j*math.tau/count
            hem=.30 if kind=='pleated' else (.67 if kind=='plaid' else .54+.055*math.cos(3*a+.7)+.018*math.sin(5*a))
            z=1.08*(1-t)+hem*t
            rx=.118+(.102 if kind=='pleated' else .085)*t**.8
            ry=.082+(.065 if kind=='pleated' else .055)*t**.8
            fold=(.0075*math.cos(a*24) if kind=='pleated' else .0026*math.sin(a*10+t*2))*t
            vs.append(((rx+fold)*math.sin(a),-.045-(ry+fold)*math.cos(a),z))
    for k in range(rows-1):
        for j in range(count):a=k*count+j;b=k*count+(j+1)%count;fs.append((a,b,b+count,a+count))
    fabric=mesh('continuous_skirt_shell',vs,fs,mat,g);recalculate(fabric)
    settle(fabric,body,'bottom',24);finish(fabric,item,.0019)
    fitted_belt('skirt_waistband',g,1.067,fabric,detail['leather'] if kind=='pleated' else mat,width=.018)
    if kind=='asymmetric':
        for side in [-1,1]:
            pts=[front_point(fabric,.042+side*.007,1.072,.005),front_point(fabric,.050+side*.009,.93,.009),front_point(fabric,.030+side*.011,.69,.011)]
            line('braided_cord',pts,.0018,detail['leather'],g)
            for z in [.72,.76,.80]:sphere('cord_bead',front_point(fabric,.030+side*.011,z,.012),(.003,.002,.004),detail['leather'],g,12,8)
    if kind=='plaid':
        for layer in range(3):
            start=.88-.075*layer;verts=[];polys=[];n=96
            for k in range(6):
                t=k/5
                for j in range(n):
                    a=j*math.tau/n;z=start-.080*t
                    # Upper seam meets the skirt; lower edge opens into a scalloped ruffle.
                    rx=.118+.085*((1.08-start)/.41)**.8 + .003+.025*t
                    ry=.082+.055*((1.08-start)/.41)**.8 + .002+.017*t
                    wave=.006*math.sin(a*18+layer*.5)*t
                    verts.append(((rx+wave)*math.sin(a),-.045-(ry+wave)*math.cos(a),z+.005*math.cos(a*18)*t))
            for k in range(5):
                for j in range(n):a=k*n+j;b=k*n+(j+1)%n;polys.append((a,b,b+n,a+n))
            ruffle=mesh('sewn_ruffle_'+str(layer),verts,polys,mat,g);recalculate(ruffle)
            so=ruffle.modifiers.new('Ruffle lining','SOLIDIFY');so.thickness=.0015;so.use_even_offset=False;apply(ruffle,so)
        hem=loft('ivory_lace_hem',[(.658,.210,.140,0,-.045),(.628,.218,.145,0,-.045)],detail['ivory'],g,144,False,.001)
        so=hem.modifiers.new('Lace lining','SOLIDIFY');so.thickness=.001;apply(hem,so)
    return g


def apply_fabric_uv(o,kind,base):
    """Original procedural fabric material, kept as a project-native generated texture."""
    size=256;image=bpy.data.images.new('Woven '+kind,width=size,height=size,alpha=False)
    pixels=[]
    for y in range(size):
        for x in range(size):
            if kind=='plaid':
                stripe=(x%64<5 or y%64<5);fine=(x%32<2 or y%32<2)
                c=(.12,.075,.047) if stripe else ((.24,.16,.10) if fine else (.33,.25,.18))
            else:
                weave=.015*math.sin(x*math.pi)*math.sin(y*math.pi)+.012*math.sin((x+y)*2.3)
                c=tuple(max(0,min(1,v+weave)) for v in base)
            pixels.extend((*c,1))
    image.pixels.foreach_set(pixels);image.pack()
    mat=o.data.materials[0].copy();mat.name='Woven '+kind;o.data.materials[0]=mat
    tex=mat.node_tree.nodes.new('ShaderNodeTexImage');tex.image=image;tex.extension='REPEAT'
    mat.node_tree.links.new(tex.outputs['Color'],mat.node_tree.nodes['Principled BSDF'].inputs['Base Color'])
    uv=o.data.uv_layers.new(name='Fabric grain')
    for p in o.data.polygons:
        for li in p.loop_indices:
            q=o.data.vertices[o.data.loops[li].vertex_index].co
            uv.data[li].uv=((q.x+q.y)*3,q.z*3)
