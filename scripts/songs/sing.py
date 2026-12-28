"""Hát một lượt đúng nốt: giữ nguyên đường cao độ tự nhiên của giọng, chỉ kéo những nốt bị lệch về đúng chỗ."""
import sys,os,json,subprocess,yaml,numpy as np
CLI=os.environ.get('CHIAKI','chiaki')+'/OpenUtau.Cli'
STEPS=sum([[f'--{k}',v] for k,v in(('steps',os.environ.get('ST','20')),('steps-variance',os.environ.get('SV','20')))],[])
VOW={'aa','ae','ah','ao','aw','ay','eh','er','ey','ih','iy','ow','oy','uh','uw'}
class L(yaml.SafeLoader): pass
class D(yaml.SafeDumper): pass
for K in(L,D): K.yaml_implicit_resolvers={c:[r for r in v if not r[0].endswith(':bool')] for c,v in K.yaml_implicit_resolvers.items()}   # the lyrics "yes" and "on" are words, not true
class Session:
    def __init__(s,seed): s.p=subprocess.Popen([CLI,'serve','--seed',str(seed)],stdin=subprocess.PIPE,stdout=subprocess.PIPE,stderr=subprocess.DEVNULL,text=True)
    def __call__(s,op,**k):
        s.p.stdin.write(json.dumps(dict(op=op,**k))+'\n');s.p.stdin.flush();r=json.loads(s.p.stdout.readline())
        if not r.get('ok'): raise SystemExit(f"{op}: {r.get('error')}")
        return r
def tune(pts,notes,spt,keep=12):
    """pts [[tick, cents]]; notes [(t0,t1,v0,v1)] note span and vowel core in ticks"""
    t=np.array([p[0] for p in pts],float);y=np.array([p[1] for p in pts],float);off=np.zeros(len(t));moved=0
    g=np.arange(t[0],t[-1]+1,5.);z=np.interp(g,t,y);w=np.zeros(len(g));tgt=np.full(len(g),np.nan)
    for t0,t1,v0,v1 in notes:
        c=(g>=v0+(v1-v0)*.2)&(g<=v0+(v1-v0)*.9)
        if c.sum()<2: continue
        m=np.median(z[c]);d=0 if abs(m)<=keep else m-np.sign(m)*keep;moved+=abs(d)>40;tgt[(g>=v0)&(g<=v1)]=d
    k=~np.isnan(tgt);sh=np.interp(g,g[k],tgt[k]) if k.any() else 0*g   # between two vowels the shift slides from one to the next
    n=max(3,int(.03/spt/5)|1);h=np.hanning(n+2)[1:-1];sh=np.convolve(np.pad(sh,n//2,'edge'),h/h.sum(),'valid')
    return [[int(a),float(round(b,1))] for a,b in zip(g,z-sh)],moved
def cores(p):
    V=[(q['tick'],q['end_tick']) for q in p['phonemes'] if q['phoneme'].split('/')[-1] in VOW];R=[]
    for n in [n for n in p['notes'] if not n['lyric'].startswith('AP')]:
        a,b=n['tick'],n['end_tick'];o=max([(min(y,b)-max(x,a),max(x,a),min(y,b)) for x,y in V] or [(0,0,0)])
        if o[0]>20: R.append((a,b,o[1],o[2]))
    return R
if __name__=='__main__':
    ustx,out,info=sys.argv[1:4];S=Session(int(sys.argv[4]) if len(sys.argv)>4 else 1);S('open',path=ustx);S('load_pitch',mode='all')
    d=S('get',detail='phonemes',curves=['pitd']);p=d['parts'][0];spt=(p['notes'][-1]['end_ms']-p['notes'][0]['ms'])/1000/(p['notes'][-1]['end_tick']-p['notes'][0]['tick'])
    pts,m=tune(p['curves']['pitd'],cores(p),spt);json.dump(dict(parts=[{k:v for k,v in p.items() if k!='curves'}]),open(info,'w'))
    t=out.replace('.r.wav','.t.ustx');S('save',path=t);S('shutdown')
    y=yaml.load(open(t),Loader=L);c=[c for c in y['voice_parts'][0]['curves'] if c['abbr']=='pitd'][0];o0=c['xs'][0]-p['curves']['pitd'][0][0]
    c['xs']=[a+o0 for a,_ in pts];c['ys']=[int(round(b)) for _,b in pts];yaml.dump(y,open(t,'w'),Dumper=D,allow_unicode=True,sort_keys=False,width=10**6)
    r=subprocess.run([CLI,'render',t,*STEPS,'--seed',sys.argv[4] if len(sys.argv)>4 else '1','--out',out],capture_output=True,text=True)
    if r.returncode: raise SystemExit(r.stderr[-400:])
    open(info,'w').write(r.stdout);print('nốt được kéo về đúng cao độ:',m,'/',len(p['notes']))
