"""Two gentle original cues. Each note tapers to silence with no click."""
from math import sin, pi, exp
from array import array
import wave
samples=24000
def write(name,notes,length):
    pcm=array('h')
    for j in range(round(length*samples)):
        t=j/samples;value=0
        for start,hz,gain,dur in notes:
            u=t-start
            if 0<=u<=dur:
                env=min(u/.012,1)*exp(-u*10)*(1-u/dur)**1.4
                value+=gain*env*(sin(2*pi*hz*u)+.16*sin(2*pi*2*hz*u))
        pcm.append(round(max(-1,min(1,value))*32767))
    with wave.open(f'res/raw/{name}.wav','wb') as w:
        w.setparams((1,2,samples,0,'NONE','not compressed'));w.writeframes(pcm.tobytes())
write('cue_lock',[(0,587.33,.21,.20)],.22)
write('cue_taken',[(0,493.88,.20,.24),(.072,659.25,.18,.23)],.33)
