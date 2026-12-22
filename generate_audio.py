"""Original 24-second calming harmonic texture; no external recordings."""
import math,wave
from array import array
from pathlib import Path
S=24000;T=24; seed=0
buf=array('h')
def hz(m):return 440*2**((m-69)/12)
chords=[(45,52,57,60,64),(41,48,53,57,60),(48,55,60,64,67),(43,50,55,59,62)]
voices=[]
for j,notes in enumerate(chords):
 for k,m in enumerate(notes):
  voices.append((6*j+k*.24,hz(m),.4+0.77*k,1/(1+k*.56)))
tau=math.tau
for i in range(S*T):
 t=i/S; out=0
 for start,f,phase,gain in voices:
  u=(t-start)%T
  if u>=8.6:continue
  env=min(1,u/.75)*math.sin(math.pi*u/8.6)**1.8
  out+=.066*gain*env*(math.sin(tau*f*u+phase)+.13*math.sin(tau*f*2*u+phase)+.046*math.sin(tau*f*3*u+.32))* (.93+.07*math.sin(tau*.19*u+phase))
 buf.append(int(max(-.8,min(.8,out))*32767))
with wave.open('/tmp/rootline-calm.wav','wb') as w:w.setparams((1,2,S,0,'NONE','not compressed'));w.writeframes(buf.tobytes())
