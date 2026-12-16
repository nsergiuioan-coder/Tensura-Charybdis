"""Blender 5.2 — decimate in bind space, sample the actual swim and its matching multipart hulls."""
import bpy,numpy as np,math,gzip,struct,sys
from pathlib import Path
w=Path(__file__).parent
out=w/'src/main/resources/assets/midnight'
tex=out/'textures/entity';tex.mkdir(exist_ok=True,parents=True)
sc=bpy.context.scene
for pic in bpy.data.images:
 if not pic.packed_file:continue
 if 'body colour' in pic.name: (tex/'skin.png').write_bytes(pic.packed_file.data)
 if 'Fin edge' in pic.name: (tex/'ridge.png').write_bytes(pic.packed_file.data)
sc.frame_set(1)
rig=next(o for o in sc.objects if o.type=='ARMATURE')
objs=[o for o in sc.objects if o.type=='MESH']
def target(o):
 n=o.name
 for k,c in [('Continuous',2950),('Wing •',710),('Pectoral',300),('Tail',356),('Shoulder',302),('Dorsal • falcate',295),('Temple',118),('Cornea',235),('Halo',202),('Inset',214),('Jaw',244),('Mouth',149),('Tongue',104),('Palate',106),('Gill',34),('Wing ray',45),('Dorsal',117)]: 
  if n.startswith(k):return c
 return 26
for o in objs:
 mod=o.modifiers.new('Game topology','DECIMATE');mod.ratio=min(1.,target(o)/sum(len(p.vertices)-2 for p in o.data.polygons));mod.use_collapse_triangulate=True
 o.modifiers.move(len(o.modifiers)-1,0)
def geom(o,dg):
 d=o.evaluated_get(dg).data
 vs=np.empty(len(d.vertices)*3,'f');ns=vs.copy()
 d.vertices.foreach_get('co',vs);d.vertices.foreach_get('normal',ns)
 return vs.reshape(-1,3),ns.reshape(-1,3),d
dg=bpy.context.evaluated_depsgraph_get();dg.update()
faces=[bytearray() for _ in range(3)]
sections={};starts={};ids={};count=0
for o in objs:
 v,n,d=geom(o,dg);name=o.name;starts[name]=count;ids[name]=np.arange(count,count+len(v))
 d.calc_loop_triangles()
 mat=o.active_material
 rgb=[min(255,round(max(x,0)**(1/2.2)*255)) for x in mat.diffuse_color[:3]]
 typ=0 if name.startswith('Continuous') else 1 if name.startswith('Shoulder') else 2
 if typ!=2:rgb=[255]*3
 if name.startswith('Wing •'):rgb=[91,161,188]
 if name.startswith('Tail'):rgb=[69,57,142]
 if name.startswith('Cornea'):rgb=[244,255,255]
 flag=1 if name.startswith(('Cornea','Halo')) else 2 if name.startswith(('Jaw','Tongue','Lower fang')) else 0
 # Partition every triangle, including teeth, horns and membranes.
 kind='body' if typ==0 else 'wing'+name[-1] if name.startswith(('Shoulder','Wing')) else 'fluke' if name.startswith('Tail') else 'pectoral'+name[-1] if name.startswith('Pectoral') else 'dorsal' if name.startswith('Dorsal') else 'temple' if name.startswith('Temple') else 'jaw' if flag==2 else 'eye' if flag==1 else 'face'
 for tri in d.loop_triangles:
  sections.setdefault(kind,[]).append([count+i for i in tri.vertices])
  for i,l in zip(tri.vertices,tri.loops):
   a,b=d.uv_layers.active.data[l].uv if typ!=2 else (.5,.5)
   faces[typ]+=struct.pack('>IffB',i+count,a,1-b,flag)+bytes(rgb)
 count+=len(v)
print('Mesh',count,'vertices,',sum(map(len,faces))//48,'triangles',flush=True)
def objids(text):
 return np.concatenate([indices for name,indices in ids.items() if name.startswith(text)])

def partition(name,tris,positions):
 centers=positions[tris].mean(1)
 span=np.ptp(centers,axis=0)
 if (span.max()<=6.5 and len(tris)<=220) or len(tris)<5:
  parts.append((name+str(len(parts)),tris))
  return
 order=np.argsort(centers[:,np.argmax(span)],kind='stable')
 for half in np.array_split(order,2):partition(name,tris[half],positions)
parts=[]
frames=40
with gzip.open(out/'midnight.mesh.gz','wb',compresslevel=5) as m,open(out/'swim.bin','wb') as hull:
 m.write(struct.pack('>ii',count,frames))
 for buf in faces:m.write(struct.pack('>i',len(buf)//16));m.write(buf)
 for fr in range(frames):
  t=1+144*fr/frames;sc.frame_set(int(t),subframe=t%1);dg.update()
  mat=rig.pose.bones['Glide'].matrix @ rig.data.bones['Glide'].matrix_local.inverted()
  inv=np.array(mat.inverted())
  pt=[];nm=[]
  for o in objs:
   v,n,d=geom(o,dg);assert len(v)==len(ids[o.name]);pt.append(v);nm.append(n)
  v=np.vstack(pt)@inv[:3,:3].T+inv[:3,3]
  n=np.vstack(nm)@np.linalg.inv(inv[:3,:3]);n/=np.maximum(np.linalg.norm(n,axis=1)[:,None],.00001)
  # Blender X/Z/-Y to Minecraft. Hold adult length at 60 even on the curled tail beat.
  length=60/(v[:,1].max()-v[:,1].min())
  pos=np.stack([v[:,0]*4.32,v[:,2]*4.32+6.6,-v[:,1]*length],1)
  m.write(np.rint(pos*640).astype('>i2').tobytes());m.write(np.rint(n[:,[0,2,1]]*[127,127,-127]).astype('i1').tobytes())
  if fr==0:
   for label,tri in sections.items():partition(label,np.array(tri),pos)
   hull.write(struct.pack('>iii',frames,count,len(parts)))
   for label,tri in parts:
    hull.write(label.encode('ascii').ljust(20,b' '))
    hull.write(struct.pack('>i',tri.size));hull.write(tri.astype('>i4').tobytes())
   print('sections',len(parts),list(sections),flush=True)
  eye=pos[objids('Cornea')].mean(0);hull.write(eye.astype('>f4').tobytes())
print('Ready',flush=True)
