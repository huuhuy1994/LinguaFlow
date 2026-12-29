import json,sqlite3,re,glob,csv,collections
from paths import REPO as SRC,WORK
pn=open(SRC+'app/src/main/java/com/linguaflow/app/core/data/PictureNames.kt').read()
paint=set(re.findall(r'"([a-z0-9_]+)"',pn[pn.index('paintings'):pn.index('private val drawings')]))
draw={"heart","together","vietnam","japan","korea","america","england"}
alias=dict(re.findall(r'"([^"]+)" to "([^"]+)"',pn))
def nk(raw):
    c=raw.strip().lower(); c=re.sub('^(art:|weather:)','',c).split(':')[0]
    d=re.sub('[^a-z0-9]+','_',c).strip('_')
    if d in paint: return d
    m=alias.get(c) or alias.get(d)
    if m and m in paint: return m
    if d.endswith('s') and len(d)>3 and d[:-1] in paint: return d[:-1]
    return d
def can(spec):
    if not spec or spec.startswith(('DIRECT:','SITUATION:','CONTRAST:')): return False
    if spec.startswith('ART:'): return nk(spec) in paint or nk(spec) in draw
    return True
con=sqlite3.connect(WORK+'d.db'); les=sqlite3.connect(WORK+'les.db')
tier1=con.execute("select en,vi,topic,pos,visual_spec,emoji from entries where tier=1").fetchall()
lv=collections.OrderedDict()
for (vj,) in les.execute("select vocab_json from lessons"):
    for v in json.loads(vj): lv.setdefault((v['en'].lower(),v['vi']),[v['visualSpec'],v['emoji'],0]); lv[(v['en'].lower(),v['vi'])][2]+=1
