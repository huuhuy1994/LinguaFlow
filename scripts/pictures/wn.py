import re,collections
from paths import MODULES
W=MODULES+'wordnet-db/dict/'
LEX="adj.all adj.pert adv.all noun.Tops noun.act noun.animal noun.artifact noun.attribute noun.body noun.cognition noun.communication noun.event noun.feeling noun.food noun.group noun.location noun.motive noun.object noun.person noun.phenomenon noun.plant noun.possession noun.process noun.quantity noun.relation noun.shape noun.state noun.substance noun.time verb.body verb.change verb.cognition verb.communication verb.competition verb.consumption verb.contact verb.creation verb.emotion verb.motion verb.perception verb.possession verb.social verb.stative verb.weather adj.ppl".split()
SYN={}  # (pos,offset)->(lex,lemmas,ptrs)
for p,f in(('n','noun'),('v','verb'),('a','adj'),('r','adv')):
    for l in open(W+'data.'+f,encoding='latin1'):
        if l.startswith('  '): continue
        a=l.split(' | ')[0].split(); off=a[0]; lex=LEX[int(a[1])]; n=int(a[3],16); lem=[re.sub(r'\(.*\)','',a[4+2*i]).replace('_',' ') for i in range(n)]
        i=4+2*n; k=int(a[i]); ptr=[(a[i+1+4*j],a[i+3+4*j].replace('s','a'),a[i+2+4*j],a[i+4+4*j]) for j in range(k)]
        SYN[(p,off)]=(lex,lem,ptr)
IDX=collections.defaultdict(list) # lemma -> [(pos,off)] theo độ phổ biến
for p,f in(('n','noun'),('v','verb'),('a','adj'),('r','adv')):
    for l in open(W+'index.'+f,encoding='latin1'):
        if l.startswith('  '): continue
        a=l.split(); k=int(a[3]); off=a[4+k+2:]; IDX[a[0].replace('_',' ').lower()]+= [(p,o) for o in off]
def senses(w,pos=None): return [s for s in IDX.get(w.lower(),[]) if pos is None or s[0]==pos]
def hyper(s): return [(p[1],p[2]) for p in SYN[s][2] if p[0] in('@','@i')]
