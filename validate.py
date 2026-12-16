"""Verify the correspondence between Blender exports and the spatial index."""
import numpy as np,struct,gzip
from pathlib import Path
w=Path('src/main/resources/assets/midnight')
with open(w/'swim.bin','rb') as f:
 n,nv,k=struct.unpack('>iii',f.read(12))
 sections={}
 for i in range(k):
  label=f.read(20).decode().strip()
  size,=struct.unpack('>i',f.read(4))
  sections[label]=np.frombuffer(f.read(size*4),'>i4').reshape(-1,3)
 eye=np.frombuffer(f.read(),dtype='>f4').reshape(n,3)
 print(n,'poses,',nv,'vertices,',k,'sections')
with gzip.open(w/'midnight.mesh.gz','rb') as f:
 assert (nv,n)==struct.unpack('>ii',f.read(8))
 faces=[]
 for g in range(3):
  c,=struct.unpack('>i',f.read(4))
  v=np.frombuffer(f.read(c*16),dtype=[('i','>i4'),('u','>f4'),('v','>f4'),('rgba','>i4')])
  faces.extend(v['i'].reshape(-1,3))
  assert v['i'].min()>=0 and v['i'].max()<nv
 assert sorted(map(tuple,faces))==sorted(map(tuple,np.concatenate(list(sections.values()))))
 print('Verified exact collision membership for',len(faces),'triangles')
 widths=[];frames=[]
 for j in range(n):
  a=np.frombuffer(f.read(6*nv),'>i2').reshape(nv,3)/640
  normals=np.frombuffer(f.read(3*nv),'i1').reshape(nv,3)
  frames.append(a)
  widths.append(a[:,2].max()-a[:,2].min())
 print('nose-tail',min(widths),max(widths))
 assert max(abs(60-np.array(widths)))<.003
 print('interpolated lengths',min(np.ptp(((a+b)/2)[:,2]) for a,b in zip(frames,frames[1:]+frames[:1])))

