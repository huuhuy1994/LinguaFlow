"""Xử lý giọng hát: nâng phụ âm, mạnh nhẹ theo câu, EQ và nén nhẹ, rất ít vang; nâng cao độ bằng cách phát nhanh hơn."""
import sys,json,numpy as np,soundfile as sf,scipy.signal as ss
UP=dict(AP=-9,t=5,k=5,p=5,s=2.5,sh=2.5,ch=4,f=8,th=6,hh=5,b=5,d=5,g=5,jh=4,v=5,dh=5,z=3,zh=3,n=2.5,m=2.5,ng=2.5,l=2.5,r=3,w=3,y=3)
def phrase(p,n,sr):
    """a line swells towards its middle and relaxes on the last note, and no two notes are equally loud"""
    Q=[q for q in p['phonemes'] if not q['phoneme'].endswith('AP')];G=[[Q[0]]];r=np.random.default_rng(7);g=np.zeros(n)
    for q in Q[1:]: (G.append([q]) if q['ms']-G[-1][-1]['ms']-G[-1][-1]['duration_ms']>120 else G[-1].append(q))
    for a in G:
        i,j=int(a[0]['ms']/1000*sr),min(n,int((a[-1]['ms']+a[-1]['duration_ms'])/1000*sr))
        if j-i<sr//2: continue
        t=np.linspace(0,1,j-i);g[i:j]+=1.3*np.sin(np.pi*t**1.15)-.6-2.2*np.clip((t-.88)/.12,0,1)**1.5
        for m in p['notes']:
            u,v=int(m['ms']/1000*sr),int(m['end_ms']/1000*sr)
            if i-sr//10<=u<j: g[u:v]+=r.normal(0,.45)
    k=np.hanning(int(.11*sr));return np.convolve(g,k/k.sum(),'same')
def ride(wav,js,out,amount=1.0):
    x,sr=sf.read(wav);d=json.load(open(js));g=np.zeros(len(x))
    for p in d['parts'][0]['phonemes']:
        up=UP.get(p['phoneme'].split('/')[-1]);
        if up and p['duration_ms']: g[int(p['ms']/1000*sr):int((p['ms']+min(p['duration_ms'],260))/1000*sr)]=up*amount
    k=np.hanning(int(.024*sr));g=np.convolve(g,k/k.sum(),'same')+phrase(d['parts'][0],len(x),sr);sf.write(out,x*10**(g/20),sr)
def bell(x,sr,f,g,q):
    A=10**(g/40);w=2*np.pi*f/sr;al=np.sin(w)/(2*q);c=np.cos(w);return ss.lfilter([1+al*A,-2*c,1-al*A],[1+al/A,-2*c,1-al/A],x)
def shelf(x,sr,f,g):
    A=10**(g/40);w=2*np.pi*f/sr;c=np.cos(w);al=np.sin(w)/2*2**.5;r=2*A**.5*al
    return ss.lfilter([A*((A+1)+(A-1)*c+r),-2*A*((A-1)+(A+1)*c),A*((A+1)+(A-1)*c-r)],[(A+1)-(A-1)*c+r,2*((A-1)-(A+1)*c),(A+1)-(A-1)*c-r],x)
def comp(x,sr,th=-20,ratio=2.5,atk=.004,rel=.12):
    e=np.sqrt(ss.lfilter([1-np.exp(-1/(sr*.01))],[1,-np.exp(-1/(sr*.01))],x**2)+1e-9);db=20*np.log10(e);over=np.maximum(0,db-th);g=-over*(1-1/ratio);k=int(.02*sr);g=ss.filtfilt(np.ones(k)/k,1,g);return x*10**(g/20)
def process(x,sr,wet=.05):
    x=x/np.sqrt(np.mean(x[np.abs(x)>.01]**2))*.1;b,a=ss.butter(2,100/(sr/2),'high');x=ss.lfilter(b,a,x)
    x=bell(x,sr,300,-2,1);x=bell(x,sr,3000,4,1.2);x=bell(x,sr,6000,2.5,1.4);x=shelf(x,sr,10000,2);x=comp(x,sr)
    r=np.random.default_rng(3);n=int(.35*sr);t=np.arange(n)/sr;ir=r.normal(0,1,(n,2))*np.exp(-t*16)[:,None];b,a=ss.butter(2,[300/(sr/2),6000/(sr/2)],'band');ir=ss.lfilter(b,a,ir,axis=0);ir/=np.sqrt((ir**2).sum(0))
    w=np.stack([ss.fftconvolve(x,ir[:,c])[:len(x)] for c in(0,1)],1);return x[:,None]*np.ones((1,2))+w*wet
if __name__=='__main__':
    wav,js,out=sys.argv[1:4];y=float(sys.argv[4]) if len(sys.argv)>4 else 0
    ride(wav,js,out+'.c.wav');x,sr=sf.read(out+'.c.wav')
    if y:  # sung lower and slower, now brought up to pitch and tempo by plain resampling
        r=2**(y/12);n=int(len(x)/r);x=ss.resample(np.pad(x,(0,0)),n)
    o=process(x,sr);sf.write(out,o/np.abs(o).max()*.8,sr)
    if y: sf.write(out.replace('.m.wav','.wav'),x,sr)
