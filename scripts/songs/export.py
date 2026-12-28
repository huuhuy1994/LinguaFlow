"""CHiAKi takes + band -> two tracks per song and one timing file"""
import numpy as np,soundfile as sf,json,os,subprocess,sys,glob
import songs,arrange,judge,vocal
SR=44100;OUT='out';TAKES='takes'
def lufs(x):
    p='stems/_m.wav';sf.write(p,x,SR,subtype='FLOAT')
    r=subprocess.run(['ffmpeg','-hide_banner','-nostats','-i',p,'-af','ebur128=peak=true','-f','null','-'],capture_output=True,text=True).stderr
    s=r[r.rindex('Summary:'):];g=lambda k:float(s.split(k)[1].split()[0]);return g('I:'),g('Peak:')
def master(x,target=-15.0):
    i,_=lufs(x);x=x*10**((target-i)/20)
    # look-ahead limiter at -1.5 dBFS
    c=10**(-3.0/20);pk=np.abs(x).max(1);need=np.minimum(1,c/np.maximum(pk,1e-9));k=int(.004*SR)
    from scipy.ndimage import minimum_filter1d,uniform_filter1d
    g=uniform_filter1d(minimum_filter1d(need,2*k+1),2*k+1);return np.clip(x*g[:,None],-c,c)
ORDER=['twinkle','abc','head_shoulders','macdonald','bingo','lamb','this_way','old_man','boat','rain','sheep','jingle']
os.makedirs(OUT,exist_ok=True);os.makedirs('stems',exist_ok=True)
def choose(s,info):
    u=s['unit'];O=arrange.INTRO*s['meter'];P=sorted(p for p in glob.glob(f"{TAKES}/{s['id']}_[0-9].wav"));T=[sf.read(p)[0] for p in P];N=max(map(len,T));T=[np.pad(x,(0,N-len(x))) for x in T]
    _,_,mel,L=arrange.timeline(s);C=[];F=[]
    for p,x in zip(P,T):
        c=p.replace('.wav','.score.json')
        if os.path.exists(c) and os.path.getmtime(c)>os.path.getmtime(p): a,b=json.load(open(c))
        else:
            m,sr=sf.read(p.replace('.wav','.m.wav'));a=judge.lines(s['id'],s,m.mean(1),sr).tolist();b=judge.offnotes(s,x,json.load(open(p.replace('.wav','.json')))).tolist();json.dump([a,b],open(c,'w'))
        C.append(a);F.append(b)
    val=lambda q,j:C[q][j]-.12*F[q][j];sec=lambda t:(O+t)*u;n=len(L)
    notes=[tuple((round(t-l['start'],2),p,round(d,2)) for t,d,p,c in mel if not c and l['start']-.01<=t<l['end']-.01) for l in L];gap=[round(L[i+1]['start']-L[i]['end'],2) if i+1<n else None for i in range(n)]
    AP=[[a['ms']/1000/2**.25 for a in json.load(open(p.replace('.wav','.json')))['parts'][0]['phonemes'] if a['phoneme'].endswith('AP')] for p in P]
    def cut(q,j):   # just before the breath that opens the line, or the quietest moment there
        if j>=n: return N
        t=sec(L[j]['start']);b=[a for a in AP[q] if t-.7<a<t]
        if b: return int((b[-1]-.02)*SR)
        a,b=int((t-.5)*SR),int((t-.08)*SR);a=max(a,0);return a+int(np.argmin(np.convolve(T[q][a:b]**2,np.ones(441)/441,'same')))
    pick=[];used={};out=np.zeros(N+SR);h=int(.012*SR)
    for i,l in enumerate(s['L']):   # a line that comes back may come from any place it is sung, but the same recording is not used twice while another is nearly as good
        pool=[(q,j) for j in range(n) if s['L'][j]['en']==l['en'] and notes[j]==notes[i] and (j==i or i==n-1 or gap[j]==gap[i]) for q in range(len(T))]
        q,j=max(pool,key=lambda z:(round(val(*z)-.15*used.get(z,0)+.01*(z[1]==i),3),-z[0]));used[(q,j)]=used.get((q,j),0)+1;pick.append((q,j))
        a,b=(0 if j==i==0 else cut(q,j)),cut(q,j+1);x=T[q][a:b].copy();k=min(h,len(x)//4);x[:k]*=np.linspace(0,1,k);x[-k:]*=np.linspace(1,0,k);d=a+int(round((L[i]['start']-L[j]['start'])*u*SR));x=x[max(0,-d):];d=max(0,d);x=x[:len(out)-d];out[d:d+len(x)]+=x
    rep=[(round(C[q][j],2),F[q][j]) for q,j in pick]
    return out,[f'{q+1}.{j}' for q,j in pick],rep
def build(s):
    paths,info=arrange.arrange(s,'stems');u=s['unit'];intro=info['intro'];N=int((info['end']+3.0)*SR)
    fit=lambda x:np.pad(x if x.ndim>1 else np.stack([x,x],1),((0,max(0,N-len(x))),(0,0)))[:N]
    comp,guide=fit(sf.read(paths[0])[0]),fit(sf.read(paths[1])[0]);clap=fit(sf.read(paths[2])[0]) if len(paths)>2 else np.zeros((N,2))
    dry,pick,rep=choose(s,info);sf.write(f'stems/{s["id"]}_dry5.wav',dry,SR)
    sf.write(f'stems/{s["id"]}_vox5.wav',vocal.process(dry,SR,.07),SR,subtype='FLOAT')
    v=fit(sf.read(f'stems/{s["id"]}_vox5.wav')[0]);L=info['lines'];a=int((intro+L[0]['start']*u-.2)*SR);b=int((intro+L[-1]['end']*u+.2)*SR)
    def ramp(inside,outside,k=int(.25*SR)):
        e=np.full(N,float(outside));e[a:b]=inside;e[max(0,a-k):a]=np.linspace(outside,inside,min(k,a));e[b:b+k]=np.linspace(inside,outside,len(e[b:b+k]));return e[:,None]
    v*=10**((-16-lufs(v[a:b])[0])/20);band=comp+guide*.9*ramp(.12,1)
    band*=10**((-25-lufs(band[a:b])[0])/20)*ramp(1,1.7);clap*=10**(-3/20)*.9
    k=int(1.3*SR);fade=np.ones(N);fade[-k:]=np.linspace(1,0,k)**1.5;fade=fade[:,None]
    vocal=master((v+band+clap*.8)*fade,-15.5);beat=master((comp*.85+guide*.95+clap*.9)*fade,-17)
    for nm,x in(('vocal',vocal),('beat',beat)):
        w=f'stems/{s["id"]}_{nm}_mix5.wav';sf.write(w,x,SR);subprocess.run(['oggenc','-Q','-q','0.5','--downmix','--serial','1','-o',f'{OUT}/{s["id"]}_{nm}.ogg',w],check=True)
    lines=[];j=lambda t,i:len(t[:i].encode('utf-16-le'))//2
    for l,t in zip(s['L'],L):
        W=[[j(l['en'],a0),j(l['en'],b0),int(round((intro+w0*u)*1000))-50,int(round((intro+w1*u)*1000))-50] for (a0,b0),(w0,w1) in zip(l['words'],t['words'])]
        lines.append(dict(en=l['en'],vi=l['vi'],start=W[0][2],end=W[-1][3],words=W))
    st=3 if s['meter']==6 else 1;beats=[int(round(x*u*1000)) for x in np.arange(0,(arrange.INTRO+info['bars'])*s['meter']+.01,st)]
    return dict(id=s['id'],title=s['title'],short=s['short'],vi=s['vi'],art=s['art'],durationMs=int(N/SR*1000),beats=beats,lines=lines),pick,rep
if __name__=='__main__':
    B={s['id']:s for s in songs.build()};only=sys.argv[1].split(',') if len(sys.argv)>1 else ORDER;J=[]
    for k in ORDER:
        if k not in only: continue
        d,p,r=build(B[k]);J.append(d);print(k,d['durationMs'],'ms chọn',p,'rõ',round(float(np.mean([x[0] for x in r])),2),'lệch',sum(x[1] for x in r),'yếu:',[(x[0],i) for i,x in enumerate(r) if x[0]<.75],flush=True)
    if len(J)==len(ORDER): json.dump(dict(version=2,songs=J),open(f'{OUT}/songs.json','w'),ensure_ascii=False,separators=(',',':'))
