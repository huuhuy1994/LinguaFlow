import json,glob,os,re,subprocess,csv
from paths import WORK as B,HERE,MULBERRY,MODULES
def load(n): return json.load(open(MODULES+f'@iconify-json/{n}/icons.json'))
SETS={'f':'fluent-emoji','o':'openmoji','n':'noto','c':'flat-color-icons'}
D={k:load(v) for k,v in SETS.items()}
MUL={os.path.basename(p)[:-4]:p for p in glob.glob(MULBERRY+'EN/*.svg')}
MULS={}
for k in MUL: MULS.setdefault(re.sub(r'_,_to$|_,_to_2$','',k),k)
def mul(name):
    for c in (name,name+'_,_to'):
        if c in MUL: return c
    return MULS.get(name)
def svg_of(pref,name):
    if pref=='m':
        k=mul(name); return open(MUL[k],encoding='utf-8').read() if k else None
    d=D[pref]; al=d.get('aliases',{}); 
    if name in al: name=al[name]['parent']
    if name not in d['icons']: return None
    i=d['icons'][name]; w=i.get('width',d.get('width',16)); h=i.get('height',d.get('height',16)); l=i.get('left',0); t=i.get('top',0)
    return f'<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" viewBox="{l} {t} {w} {h}" width="{w}" height="{h}">{i["body"]}</svg>'
def exists(ref):
    p,n=ref.split(':',1); 
    if p=='m': return mul(n) is not None
    if p in D: return n in D[p]['icons'] or n in D[p].get('aliases',{})
    if p=='flag': return os.path.exists(MODULES+f'@iconify-json/circle-flags/icons.json') and n in FL['icons']
    return False
FL=load('circle-flags'); D['flag']=FL
def render(refs,size=300,out='png'):
    todo=[]
    for r in sorted(set(refs)):
        p,n=r.split(':',1); f=B+out+'/'+re.sub(r'[^A-Za-z0-9_.-]','_',r)+'.png'
        if os.path.exists(f): continue
        s=svg_of(p,n)
        if s is None: print('KHÔNG CÓ',r); continue
        todo.append([r,s])
    if todo:
        json.dump(todo,open(B+'todo.json','w')); print(subprocess.run(['node',str(HERE/'render.js'),B+'todo.json',B+out,str(size)],cwd=B,env=dict(os.environ,NODE_PATH=MODULES),capture_output=True,text=True).stdout)
def png(r,out='png'): return B+out+'/'+re.sub(r'[^A-Za-z0-9_.-]','_',r)+'.png'
