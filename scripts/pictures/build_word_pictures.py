"""Dựng gói tranh từ vựng, bảng nối từ với tranh và PictureWords.kt. Cách chạy: xem README.md."""
import sys,os,io,gzip,zipfile,json
from relate import *
from clear import clear
from PIL import Image
import icons,compose
from paths import REPO,WORK
ADULT=set('hustler slattern succubus cuckold concubine mistress harlot streetwalker courtesan foreskin prepuce handmaiden abortionist hangman executioner lyncher torturer'.split())
TOPK={'computer_tech':'computer','conversation':KEY['chat'],'cook_food':'cooking','idea':KEY['idea'],'land':KEY['land'],'movement':KEY['movement'],'paw_prints':KEY['animal'],'person':KEY['person'],'airplane':'plane','electric':KEY['electric']}
def tk(t): 
    k=TOPK.get(t) or KEY.get(t.replace('_',' ')) or t
    assert k in SPEC or k in paint,(t,k); return k
def topic(w,vi):
    v=vi.lower(); a=re.findall(r'\(([^)]*)\)',v); lab=' '.join('('+x+')' for x in a)
    for r,t in TOP:
        if re.search(r,lab): return tk(t)
    s=[x for p in 'nvar' for x in senses(w,p)[:1]]
    h=head(vi)
    for r,t in VIT:
        if t in('person','plant','paw_prints') and re.search(r,h): return tk(t)
    for x in s:
        t=LEXT.get(SYN[x][0])
        if t: return tk(t)
    for r,t in VIT:
        if re.search(r,h): return tk(t)
    return None
out={}; n=collections.Counter()
for i,en,vi,pos,tier,vs,tp in ROW:
    w=en.lower()
    if w in out: continue
    if w in E: out[w]='ART:'+E[w]; n['E']+=1
    elif w in R and w not in ADULT: out[w]='KIN:'+KEY[R[w]]; n['R']+=1
    else:
        t=topic(w,vi)
        if t: out[w]='TOPIC:'+t; n['T']+=1
        else: n['-']+=1
# Từ chức năng: biểu tượng lĩnh vực của chúng chỉ là trùng tên ("be" là ký hiệu hóa học), nên bỏ đi hoặc dùng tranh gần nghĩa
FUNC={'me':'i','myself':'i','yourself':'you','himself':'he','herself':'she','our':'we','ours':'we','their':'they','theirs':'they','has':'have','had':'have','did':'do',
      'every':'all','each':'all','everything':'all','anything':'something','anyone':'who','anybody':'who','other':'another','often':'sometimes','once':'one','could':'can','should':'must','until':'wait','to':'into',
      'mum':'mom','bye':'goodbye','french':'france','wow':'surprise','search':'find','image':'picture','going':'go','doing':'do','getting':'get','telling':'tell','turned':'turn','cycle':'bicycle',
      'closed':'close','completed':'finish','working':'work','watching':'see','wanted':'want','produce':'make','produced':'make','switch':'light switch','track':'railway','service':'waiter','expect':'wait',
      'replace':'change','course':'lesson','unit':'book','episode':'television','media':'television','title':'book','draft':'paper','main':'important','male':'man','member':'group','pop':'balloon',
      'appreciate':'thank','lay':'hen','polish':'clean','stock':'box','press':'push','jersey':'shirt','develop':'grow','better':'good','charge':'battery','application':'app','learned':'learn','united':'team'}
for w in 'am are be being been was were might will even side mark normal while a an the real self means let till spot scale regular official feature fail times might'.split()+['a b c']:
    if out.get(w,'').startswith('TOPIC'): del out[w]
for w,p in FUNC.items():
    if not out.get(w,'').startswith('ART'): out[w]='KIN:'+(KEY.get(p) or p)
out['grey']=next(vs for i,en,vi,pos,tier,vs,tp in ROW if en=='gray')
print(n,sum(n.values()))
os.makedirs(REPO+'scripts/dictionary',exist_ok=True)
with open(REPO+'scripts/dictionary/word_pictures.tsv.gz','wb') as f:
    with gzip.GzipFile(filename='',mode='wb',fileobj=f,compresslevel=9,mtime=0) as z: z.write(''.join(f'{k}\t{v}\n' for k,v in sorted(out.items())).encode())
print('tsv',os.path.getsize(REPO+'scripts/dictionary/word_pictures.tsv.gz'))
used={v.split(':',1)[1] for v in out.values() if not v.startswith('COLOR')}|set(KEY[w] for w in BASE)
pics=sorted(k for k in SPEC if k in used); print('tranh dùng',len(pics))
SZ,Q=[int(v) for v in (sys.argv[1:3] or (200,62))]
icons.render([r for k in pics for r in compose.refs(SPEC[k]) if not r.startswith('w:')])
Z=REPO+'app/src/main/assets/linguaflow_art_words_v97.zip'
with zipfile.ZipFile(Z,'w',zipfile.ZIP_STORED) as z:
    for k in pics:
        b=io.BytesIO(); compose.compose(k,SPEC[k]).resize((SZ,SZ),Image.LANCZOS).save(b,'WEBP',quality=Q,method=6)
        zi=zipfile.ZipInfo(k+'.webp',(2026,12,29,0,0,0)); zi.external_attr=0o644<<16; z.writestr(zi,b.getvalue())
print('gói tranh',os.path.getsize(Z))
json.dump({'pics':pics,'key':KEY,'base':list(BASE),'spec':SPEC},open(WORK+'final.json','w'))
def chunks(words,limit=60000):
    cur='';r=[]
    for w in words:
        if len(cur)+len(w)+1>limit: r.append(cur);cur=''
        cur+=(' ' if cur else '')+w
    return r+[cur]
al=sorted((slug(w),KEY[w]) for w in BASE if slug(w)!=KEY[w] and KEY[w] in SPEC|{p:1 for p in paint})
def wrap(s,n=150):
    ls=[];cur=''
    for w in s.split(' '):
        if len(cur)+len(w)+1>n: ls.append(cur);cur=''
        cur+=(' ' if cur else '')+w
    return ls+[cur]
def lit(s): return ' +\n'.join('        "'+l+(' ' if i<len(wrap(s))-1 else '')+'"' for i,l in enumerate(wrap(s)))
kt='''package com.linguaflow.app.core.data

/**
 * Tranh minh họa cho từng từ, do scripts/pictures/build_word_pictures.py tạo ra. Không sửa tay.
 *
 * [KEYS]: tên các tranh trong gói linguaflow_art_words_v97.zip.
 * [CLEAR]: những tranh bé nhìn là gọi được tên. Tranh có dấu "~" chỉ gợi ý nghĩa (ví dụ "vì", "thương lượng"),
 * nên không dùng để hỏi "đây là gì?".
 * [SAME]: những từ dùng chung tranh với từ khác, ghi "từ=tên tranh".
 */
object PictureWords {
    val KEYS: List<String> by lazy { K.split(' ').map { it.removeSuffix("~") } }
    val CLEAR: Set<String> by lazy { K.split(' ').filter { !it.endsWith("~") }.toHashSet() }
    val SAME: Map<String, String> by lazy { S.split(' ').associate { it.substringBefore('=') to it.substringAfter('=') } }

    private const val K =
'''+lit(' '.join(k+('' if clear(k) else '~') for k in pics))+'''

    private const val S =
'''+lit(' '.join(f'{a}={b}' for a,b in al))+'''
}
'''
open(REPO+'app/src/main/java/com/linguaflow/app/core/data/PictureWords.kt','w').write(kt); print('kt',len(kt),len(al))
