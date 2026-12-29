from paths import WORK,WORDS
import json,re,sqlite3,collections,unicodedata
import compose
from wn import *
from base import paint,alias
from wordfreq import zipf_frequency as zf
con=sqlite3.connect(WORK+'d.db')
ROW=con.execute('select id,en,vi,pos,tier,visual_spec,topic from entries order by id').fetchall()
def read(f): return [l.rstrip('\n').split(' = ',1) for l in open(WORDS+f,encoding='utf-8') if ' = ' in l]
AUTODROP=set('bald|fuzzy|potentiometer|sour cream|smoke|poker|asterisk|vampire bat|mark|side|against|around|bumpy|either|cafeteria|castor sugar|clinical thermometer|petticoat|spine|flannel|smear|potent|bladder|closed|hip'.split('|'))-{'smoke'}
def slug(w): return re.sub('[^a-z0-9]+','_',w.lower()).strip('_')
SPEC={}         # khóa tranh -> công thức vẽ
KEY={}          # từ -> khóa tranh
for p in paint:
    if not p.startswith(('bg_','robot_3d')): KEY[p.replace('_',' ')]=p
for d in ('heart','together'): KEY.setdefault(d,d)
byspec={}
def put(w,spec,force=False):
    w=w.lower()
    if w in KEY and not force: return
    c=compose.choose(spec); assert c,(w,spec)
    if c in byspec: KEY[w]=byspec[c]; return
    k=slug(w)
    if k in SPEC or k in paint: k+='_2'
    SPEC[k]=c; byspec[c]=k; KEY[w]=k
OLD={'sleep':'sleep_bed'}
for f in('cur1.txt','cur2.txt','cur3.txt','cur4.txt'):
    for w,s in read(f): put(w,s)
for w,s in read('auto.txt'):
    if w not in AUTODROP: put(w,s)
BASE=dict(KEY)
print('từ có tranh trực tiếp',len(KEY),'tranh mới',len(SPEC))
