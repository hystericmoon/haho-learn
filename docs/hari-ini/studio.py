"""Looks at Haho on a plain stage, same light as the ship: studio.py -- outfit=.. pose=.. out=.. k=.. spp=.. ang=.."""
import bpy,sys,math
sys.path.insert(0,__import__('os').path.dirname(__import__('os').path.abspath(__file__)))
import os
A=dict(a.split('=') for a in sys.argv[sys.argv.index('--')+1:]);bpy.ops.wm.read_factory_settings(use_empty=True)
import kid,kidtex
if not os.path.exists(kid.KT+'batik.png'):kidtex.make()
from mathutils import Vector
S=bpy.context.scene;S.render.engine='CYCLES';C=S.cycles;C.samples=int(A.get('spp',24));C.use_denoising=True;C.denoiser='OPENIMAGEDENOISE';C.max_bounces=5;C.sample_clamp_indirect=4;S.view_settings.view_transform='Khronos PBR Neutral'
W=bpy.data.worlds.new('w');S.world=W;W.use_nodes=True;N,L=W.node_tree.nodes,W.node_tree.links;bg=N['Background'];e=N.new('ShaderNodeTexEnvironment');e.image=bpy.data.images.load(kid.T+'sky.hdr');tc=N.new('ShaderNodeTexCoord');mp=N.new('ShaderNodeMapping');mp.inputs['Rotation'].default_value[2]=math.radians(150);L.new(tc.outputs['Generated'],mp.inputs[0]);L.new(mp.outputs[0],e.inputs[0]);L.new(e.outputs[0],bg.inputs[0]);bg.inputs[1].default_value=.75
b2=N.new('ShaderNodeBackground');b2.inputs[0].default_value=(*kid.lin(A.get('bg','DDF1EF')),1);lp=N.new('ShaderNodeLightPath');ms=N.new('ShaderNodeMixShader');L.new(lp.outputs['Is Camera Ray'],ms.inputs[0]);L.new(bg.outputs[0],ms.inputs[1]);L.new(b2.outputs[0],ms.inputs[2]);L.new(ms.outputs[0],N['World Output'].inputs[0])
sn=bpy.data.lights.new('sun','SUN');sn.energy=4.4;sn.angle=.035;sn.color=(1,.9,.74);so=kid.link(bpy.data.objects.new('sun',sn));so.rotation_euler=Vector((.62,1,-.95)).to_track_quat('-Z','Y').to_euler()
r=kid.build(*[A.get(k,d) for k,d in(('outfit','sekolah'),('scarf','cocok'),('pattern','tegak'),('item','pensil_merah'),('pose','angkat'))],yaw=float(A.get('ang',0)),signs=A.get('signs'),head=float(A.get('head',kid.HEAD)))
bpy.ops.mesh.primitive_plane_add(size=60);p=bpy.context.object;p.is_shadow_catcher=False;p.data.materials.append(kid.fab('fl',A.get('bg','DDF1EF'),sheen=0,rough=1))
k=float(A.get('k',1));w,h=int(A.get('w',620)),int(A.get('h',760));S.render.resolution_x,S.render.resolution_y=int(w*k),int(h*k);U=float(A.get('u',150));cx,cz=float(A.get('cx',-.1)),float(A.get('cz',2.05))
D=30;EL=math.radians(float(A.get('el',11)));cam=bpy.data.cameras.new('c');co=kid.link(bpy.data.objects.new('c',cam));S.camera=co;fw=Vector((0,math.cos(EL),-math.sin(EL)));co.location=Vector((cx,0,cz))-fw*D;co.rotation_euler=(-fw).to_track_quat('Z','Y').to_euler();cam.sensor_fit='AUTO';cam.sensor_width=36;cam.lens=36*D*U/max(w,h)
if 'hide' in A:
    for o in list(S.objects):
        if o.name.split('.')[0] in A['hide'].split('+'):bpy.data.objects.remove(o)
if 'clear' in A:p.visible_camera=False;S.render.film_transparent=True;S.render.image_settings.color_mode='RGBA'
S.render.filepath=A['out'];bpy.ops.render.render(write_still=True)
