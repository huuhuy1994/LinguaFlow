from paths import *
import icons,re,csv,json,sqlite3,collections
from wn import *
con=sqlite3.connect('d.db')
DIC={}
for en,vi,pos,tier in con.execute('select en,vi,pos,tier from entries order by tier'): DIC.setdefault(en.lower(),(en,vi,pos,tier))
tone=re.compile(r'(light|medium|dark)(-(light|medium|dark))?$|-(light|medium|medium-light|medium-dark|dark)$|skin-tone')
cat={}
for r in csv.DictReader(open(MULBERRY+'scripts/data/symbol-info.csv',encoding='utf-8-sig')): cat[r['symbol-en']]=(r['category-en'],r['rated'],r['tags'])
cand=collections.defaultdict(list)
for k in icons.D['f']['icons']:
    if tone.search(k): continue
    cand[k.replace('-',' ')].append('f:'+k)
for k in icons.MUL:
    c=cat.get(k,('','0',''))
    if c[1]!='0' or c[0] in('Country Maps','Communication Aid','Alphabet') or k.startswith('football_kit'): continue
    n=re.sub(r'_,_to(_\d)?$','',k); verb=n!=k
    n=re.sub(r'_-_.*$','',n); n=re.sub(r'(_\d+[a-d]?)+$','',n).replace('_',' ').lower().strip()
    cand[n].append('m:'+k)
for k in icons.D['o']['icons']:
    if tone.search(k) or 'flag' in k: continue
    n=k.replace('-',' ')
    if n not in cand: cand[n].append('o:'+k)
for k in icons.D['n']['icons']:
    if tone.search(k) or 'flag' in k: continue
    n=k.replace('-',' ')
    if n not in cand: cand[n].append('n:'+k)
