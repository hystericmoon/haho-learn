"""Renders Haho in loose pieces, so the app can dress him without a picture for every combination.
   pieces.py -- jobs=sekolah,langit out=pcs/   jobs: an outfit id, or n d m k (head sets), item, sign, tint
Everything is seen from one fixed camera, so the pieces fit when laid on the same spot. pack_haho.py crops and packs them."""
import bpy,sys,math,os,json
H=os.path.dirname(os.path.abspath(__file__))+'/';sys.path.insert(0,H)
A=dict(a.split('=') for a in sys.argv[sys.argv.index('--')+1:]);OUT=A.get('out',H+'pcs/');os.makedirs(OUT,exist_ok=True)
import kid,kidtex,numpy as np
if not os.path.exists(kid.KT+'batik.png'):kidtex.make()
from mathutils import Vector
from bpy_extras.object_utils import world_to_camera_view as w2c
U=126;FW,FH=4.7,5.95;CZ=2.36
kid.SC['abu']='A6A6A6 A6A6A6';kid.POSES.update(d=dict(nod=8),k=dict(peciY=-34),n={},m=kid.POSES['jalan'])
G=dict(legs=('leg','fold','shoe','sole','welt'),torso=('bag','flap','handle','koko','hem','patch','piping','btn','btnrim','strap'),arms=('sleeve','sh','cuff','hand'),head=('face','hair','ear'),scarf=('lower','upper','tail','fringe'),peci=('cap','band'),sign=('sign',))
def scene():
    bpy.ops.wm.read_factory_settings(use_empty=True);S=bpy.context.scene;S.render.engine='CYCLES';C=S.cycles;C.samples=int(A.get('spp',24));C.use_denoising=True;C.denoiser='OPENIMAGEDENOISE';C.max_bounces=5;C.sample_clamp_indirect=4;S.view_settings.view_transform='Khronos PBR Neutral'
    if 'threads' in A:S.render.threads_mode='FIXED';S.render.threads=int(A['threads'])
    W=bpy.data.worlds.new('w');S.world=W;W.use_nodes=True;N,L=W.node_tree.nodes,W.node_tree.links;bg=N['Background'];e=N.new('ShaderNodeTexEnvironment');e.image=bpy.data.images.load(kid.T+'sky.hdr');tc=N.new('ShaderNodeTexCoord');mp=N.new('ShaderNodeMapping');mp.inputs['Rotation'].default_value[2]=math.radians(150);L.new(tc.outputs['Generated'],mp.inputs[0]);L.new(mp.outputs[0],e.inputs[0]);L.new(e.outputs[0],bg.inputs[0]);bg.inputs[1].default_value=.75
    sn=bpy.data.lights.new('sun','SUN');sn.energy=4.4;sn.angle=.035;sn.color=(1,.9,.74);so=kid.link(bpy.data.objects.new('sun',sn));so.rotation_euler=Vector((.62,1,-.95)).to_track_quat('-Z','Y').to_euler()
    bpy.ops.mesh.primitive_plane_add(size=60);p=bpy.context.object;p.name='floor';p.data.materials.append(kid.fab('fl','DDF1EF',sheen=0,rough=1));p.visible_camera=False
    k=float(A.get('k',1));S.render.resolution_x,S.render.resolution_y=round(FW*U*k),round(FH*U*k);S.render.film_transparent=True;S.render.image_settings.color_mode='RGBA'
    D=30;EL=math.radians(11);cam=bpy.data.cameras.new('c');co=kid.link(bpy.data.objects.new('c',cam));S.camera=co;fw=Vector((0,math.cos(EL),-math.sin(EL)));co.location=Vector((0,0,CZ))-fw*D;co.rotation_euler=(-fw).to_track_quat('Z','Y').to_euler();cam.sensor_fit='AUTO';cam.sensor_width=36;cam.lens=36*D/max(FW,FH);return S
def group(o):
    n=o.name.split('.')[0];g=next((g for g,v in G.items() if n in v),'item')
    if g=='arms':x=np.empty(len(o.data.vertices)*3);o.data.vertices.foreach_get('co',x);g='armR' if x.reshape(-1,3)[:,0].mean()+o.location.x>0 else 'armL'
    return g
def shoot(name,cfg,shots,k=None):
    """shots: file name -> (groups to show, groups that cut them)"""
    todo={n:v for n,v in shots.items() if not os.path.exists(OUT+n+'.png')}
    if not todo:return
    S=scene();kid.build(**cfg)
    if k:S.render.resolution_percentage=int(k*100)
    M=[o for o in S.objects if o.type=='MESH' and o.name!='floor'];g={o:group(o) for o in M}
    for n,(show,cut) in todo.items():
        arms={'armL','armR','item'};loose=not arms&set(show)
        for o in M:
            o.visible_camera=g[o] in show or g[o] in cut;o.is_holdout=g[o] in cut
            o.visible_diffuse=g[o]!='item' or 'item' in show # the hand must look whole around any item
            # arms, items and signs change with the pose, so no other piece may carry their shadow
            o.visible_shadow=not((g[o] in arms and loose) or(g[o] in('sign','item') and g[o] not in show))
        S.view_settings.view_transform='Khronos PBR Neutral';S.cycles.samples=int(A.get('spp',24));S.cycles.use_denoising=True
        if n.endswith('_2'): # where the second colour goes, as plain white on black
            S.view_settings.view_transform='Raw';S.cycles.samples=16;S.cycles.use_denoising=False
            for m in bpy.data.materials:
                if m.name=='scarf':N,L=m.node_tree.nodes,m.node_tree.links;e=N.new('ShaderNodeEmission');L.new(N['MASK'].outputs[0],e.inputs[0]);L.new(e.outputs[0],next(x for x in N if x.type=='OUTPUT_MATERIAL').inputs[0])
        S.render.filepath=OUT+n+'.tmp.png';bpy.ops.render.render(write_still=True);os.rename(OUT+n+'.tmp.png',OUT+n+'.png');print('DONE',n,flush=True)
B=dict(outfit='sekolah',scarfc='abu',pattern='tegak',item='pensil_merah')
TWO=('datar','wajik','zigzag')
for j in A['jobs'].split(','):
    if j in kid.CL:
        c=dict(B,outfit=j);T=('torso',)
        shoot(j,dict(c,pose='berdiri'),{f'{j}_legs_stand':(('legs',),()),f'{j}_torso':(T,()),f'{j}_arm_left':(('armL',),T),f'{j}_arm_right':(('armR',),T)})
        shoot(j,dict(c,pose='angkat'),{f'{j}_arm_up':(('armL',),T)})
        shoot(j,dict(c,pose='senang'),{f'{j}_legs_jump':(('legs',),()),f'{j}_arms_cheer':(('armL','armR'),T)})
        shoot(j,dict(c,pose='sedih'),{f'{j}_arms_sad':(('armL','armR'),T)})
        shoot(j,dict(c,pose='marah'),{f'{j}_arms_hips':(('armL','armR'),T)})
        shoot(j,dict(c,pose='kaget'),{f'{j}_arms_wow':(('armL','armR'),T)})
        shoot(j,dict(c,pose='pikir'),{f'{j}_arm_think':(('armR',),('torso','scarf','head','peci'))})
        shoot(j,dict(c,pose='jalan'),{f'{j}_legs_march':(('legs',),()),f'{j}_torso_march':(T,()),f'{j}_arms_march':(('armL','armR'),T)})
    if j in('n','d','m','k'):
        for p in(('tegak',) if j=='k' else('tegak','polos','rajut')+TWO):
            s={}
            if p=='tegak':s={f'head_{j}':(('head',),())};j=='k' or s.update({f'peci_{j}':(('peci',),())})
            if j!='k':s[f'scarf_{j}_{p}']=(('scarf',),('head','peci'))
            if p in TWO:s[f'scarf_{j}_{p}_2']=(('scarf',),('head','peci'))
            shoot(j,dict(B,pattern=p,pose=j),s)
    if j=='item':
        for i in('pensil_merah','pensil_toska','pensil_biru','pensil_putih','bendera'):shoot(j,dict(B,item=i,pose='angkat'),{f'item_{i}':(('item',),('armL',))})
    if j=='sign':
        for p in('syukur','senang','sedih','marah','kaget','pikir'):shoot(j,dict(B,pose=p,signs='A6A6A6'),{f'sign_{p}':(('sign',),())})
    if j=='tint': # how grey turns into each colour, measured once
        for c in('abu','merah','krem','biru','hijau','putih','koral'):
            for w in(0,1):
                kid.SC['x']=' '.join([kid.SC[c].split()[w]]*2);shoot(j,dict(B,scarfc='x',pose='berdiri'),{f'tint_{c}{w}':(('scarf',),('head','peci'))},.4)
        for c in('A6A6A6','2070DC','FFF6E8'):shoot(j,dict(B,pose='pikir',signs=c),{f'tint_sign_{c}':(('sign',),())},.4)
S=scene();bpy.context.view_layer.update();P=lambda x,y,z:(lambda v:[v.x*S.render.resolution_x,(1-v.y)*S.render.resolution_y])(w2c(S,S.camera,Vector((x,y,z))))
json.dump(dict(size=[S.render.resolution_x,S.render.resolution_y],feet=P(0,0,0),neck=P(0,0,1.9),peci=P(0,.03,2.8),up1=P(0,0,1)),open(OUT+'frame.json','w'))
