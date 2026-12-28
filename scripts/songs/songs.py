"""Traditional children's songs (all first published before 1929).  Melodies in ABC notation, one note (or one
parenthesised group) per syllable; L is the unit length."""
import re
from fractions import Fraction as Fr
# số âm tiết của từng từ, dấu chấm ngăn cách âm tiết
P={}
def d(s):
    for e in s.split(';'):
        e=e.strip()
        if e: w,p=e.split(); P[w]=p.split('.')
d("""twinkle twˈɪŋ.kᵊl;little lˈɪ.Tᵊl;star stˈɑɹ;how hˌW;i ˌI;wonder wˈʌn.dəɹ;what wˌʌt;you ju;are ˈɑɹ;up ˈʌp;above ə.bˈʌv;
the ðə;world wˈɜɹld;so sˌO;high hˈI;like lˈIk;a ə;an ən;diamond dˈI.mənd;in ɪn;sky skˈI;
A ˈA;B bˈi;C sˈi;D dˈi;E ˈi;F ˈɛf;G ʤˈi;H ˈAʧ;I ˈI;J ʤˈA;K kˈA;L ˈɛl;M ˈɛm;N ˈɛn;O ˈO;P pˈi;Q kjˈu;R ˈɑɹ;S ˈɛs;T tˈi;U jˈu;V vˈi;W dˈʌ.bᵊl.ju;X ˈɛks;Y wˈI;Z zˈi;Cs sˈiz;
and ænd;now nˈW;know nˈO;my mI;next nˈɛkst;time tˈIm;won't wˌOnt;sing sˈɪŋ;with wɪð;me mˌi;
head hˈɛd;shoulders ʃˈOl.dəɹz;knees nˈiz;toes tˈOz;eyes ˈIz;ears ˈɪɹz;mouth mˈWθ;nose nˈOz;
old ˈOld;macdonald mək.dˈɑn.ᵊld;had hæd;farm fˈɑɹm;on ˈɑn;that ðæt;he hi;cow kˈW;moo mˈu;here hˈɪɹ;there ðˈɛɹ;ev'rywhere ˈɛv.ɹi.wˌɛɹ;duck dˈʌk;quack kwˈæk;pig pˈɪɡ;oink ˈYŋk;
rain ɹˈAn;go ɡˌO;away ə.wˈA;come kˌʌm;again ə.ɡˈɛn;another ə.nˈʌ.ðəɹ;day dˈA;children ʧˈɪl.dɹən;want wˈɑnt;to tə;play plˈA;spain spˈAn;never nˈɛ.vəɹ;show ʃˈO;your jʊɹ;face fˈAs;
baa bˈɑ;black blˈæk;sheep ʃˈip;have hæv;any ˈɛ.ni;wool wˈʊl;yes jˈɛs;sir sˈɜɹ;three θɹˈi;bags bˈæɡz;full fˈʊl;one wˈʌn;for fɔɹ;master mˈæ.stəɹ;dame dˈAm;boy bˈY;who hˌu;lives lˈɪvz;down dˈWn;lane lˈAn;
row ɹˈO;boat bˈOt;gently ʤˈɛnt.li;stream stɹˈim;merrily mˈɛ.ɹɪ.li;life lˈIf;is ɪz;but bʌt;dream dɹˈim;
mary mˈɛ.ɹi;lamb lˈæm;its ɪts;fleece flˈis;was wʌz;white wˈIt;as æz;snow snˈO;went wˈɛnt;sure ʃˈʊɹ;followed fˈɑ.lOd;her hɜɹ;school skˈul;which wˌɪʧ;against ə.ɡˈɛnst;rule ɹˈul;
this ðˈɪs;way wˈA;we wi;wash wˈɑʃ;our ˌWɹ;early ˈɜɹ.li;morning mˈɔɹ.nɪŋ;brush bɹˈʌʃ;teeth tˈiθ;comb kˈOm;hair hˈɛɹ;
man mˈæn;played plˈAd;two tˈu;four fˈɔɹ;five fˈIv;knick nˈɪk;knack nˈæk;thumb θˈʌm;shoe ʃˈu;knee nˈi;door dˈɔɹ;hive hˈIv;paddy pˈæ.di;whack wˈæk;give ɡˈɪv;dog dˈɔɡ;bone bˈOn;came kˈAm;rolling ɹˈO.lɪŋ;home hˈOm;
farmer fˈɑɹ.məɹ;bingo bˈɪŋ.ɡO;his hɪz;name nˈAm;namo nˈAm.O;
dashing dˈæ.ʃɪŋ;through θɹu;horse hˈɔɹs;open ˈO.pᵊn;sleigh slˈA;o'er ˈɔɹ;fields fˈildz;laughing lˈæ.fɪŋ;all ˈɔl;bells bˈɛlz;bobtail bˈɑb.tˌAl;ring ɹˈɪŋ;making mˈA.kɪŋ;spirits spˈɪ.ɹɪts;bright bɹˈIt;fun fˈʌn;it ɪt;ride ɹˈId;sleighing slˈA.ɪŋ;song sˈɔŋ;tonight tə.nˈIt;oh ˈO;jingle ʤˈɪŋ.ɡᵊl;hey hˈA;clap *""")
S=[]
def song(**k): S.append(k)
def rep(tpl,**kw):
    for k,v in kw.items(): tpl=tpl.replace('{'+k+'}',v)
    return tpl
# each line: (English text shown, Vietnamese meaning, sung words (default = text), ABC, chords one per half bar or bar)
song(id='twinkle',title='Twinkle, Twinkle, Little Star',short='Twinkle Star',vi='Ngôi sao nhỏ',meter=4,unit=60/100,key=2,art=['star','moon','night'],feel='lullaby',lines=[
 ("Twinkle, twinkle, little star,","Lấp lánh, lấp lánh, ngôi sao nhỏ,","C C G G|A A G2","C C|F C"),
 ("How I wonder what you are!","Tớ tự hỏi bạn là ai thế nhỉ!","F F E E|D D C2","F C|G7 C"),
 ("Up above the world so high,","Trên cao tít, cao hơn cả thế giới,","G G F F|E E D2","C F|C G7"),
 ("Like a diamond in the sky.","Như viên kim cương giữa bầu trời.","G G F F|E E D2","C F|C G7"),
 ("Twinkle, twinkle, little star,","Lấp lánh, lấp lánh, ngôi sao nhỏ,","C C G G|A A G2","C C|F C"),
 ("How I wonder what you are!","Tớ tự hỏi bạn là ai thế nhỉ!","F F E E|D D C2","F C|G7 C")])
song(id='abc',title='The Alphabet Song',short='ABC Song',vi='Bảng chữ cái',meter=4,unit=60/88,key=2,art=['apple','book','pencil'],feel='bounce',lines=[
 ("A B C D E F G,","A B C D E F G,","C C G G|A A G2","C C|F C"),
 ("H I J K L M N O P,","H I J K L M N O P,","F F E E|D/ D/ D/ D/ C2","F C|G7 C"),
 ("Q R S, T U V,","Q R S, T U V,","G G F2|E E D2","C F|C G7"),
 ("W X, Y and Z.","W X, Y và Z.","G/ G/ G F2|E E D2","C F|C G7"),
 ("Now I know my A B Cs,","Giờ tớ đã thuộc bảng chữ cái,","C C G G|A A G2","C C|F C"),
 ("Next time won't you sing with me?","Lần sau bạn hát cùng tớ nhé?","F F E E|D D C2","F C|G7 C")])
H=[("Head, shoulders, knees and toes, knees and toes,","Đầu, vai, đầu gối và ngón chân, gối và ngón chân,","G2 A/ G/ ^F/ G/|E G/ G/ G2","C|C"),
 ("Head, shoulders, knees and toes, knees and toes,","Đầu, vai, đầu gối và ngón chân, gối và ngón chân,","G2 A/ G/ ^F/ G/|D G/ G/ G z","C|G7"),
 ("And eyes and ears and mouth and nose,","Và mắt, và tai, và miệng, và mũi,","<(E/ D/)|C E G c|(d/ c/) (B/ c/) A2","C|F"),
 ("Head, shoulders, knees and toes, knees and toes!","Đầu, vai, đầu gối và ngón chân, gối và ngón chân!","B2 B/ G/ A/ B/|c c/ c/ c2","G7|C")]
song(id='head_shoulders',title='Head, Shoulders, Knees and Toes',short='Head & Shoulders',vi='Đầu, vai, gối',meter=4,unit=60/100,key=-1,art=['head','shoulder','knee'],feel='march',lines=H+H)
mac=[]
for an,so,vi in(('cow','moo','con bò'),('duck','quack','con vịt'),('pig','oink','con heo')):
    q={'moo':'ụm bò','quack':'cạp cạp','oink':'ụt ịt'}[so]
    A_='an' if an=='pig' else 'a'
    mac+=[("Old MacDonald had a farm, E-I-E-I-O!","Ông MacDonald có một nông trại, i-ai-i-ai-ô!","G G G D|E E D2|B B A A|G3 z","G|C G|G D7|G"),
     (f"And on that farm he had a {an}, E-I-E-I-O!",f"Ở nông trại đó ông có {vi}, i-ai-i-ai-ô!","<D|G G G D|E E D2|B B A A|G3 z","G|C G|G D7|G"),
     (f"With {A_} {so}-{so} here, and {A_} {so}-{so} there,",f"{q.capitalize()} chỗ này, {q} chỗ kia,","<D/ D/|G G G D/ D/|G G G2","G|G"),
     (f"Here {A_} {so}, there {A_} {so}, ev'rywhere {A_} {so}-{so},",f"Đây {q}, kia {q}, khắp nơi {q},","G/ G/ G G/ G/ G|G/ G/ G/ G/ G G","G|G"),
     ("Old MacDonald had a farm, E-I-E-I-O!","Ông MacDonald có một nông trại, i-ai-i-ai-ô!","G G G D|E E D2|B B A A|G4","G|C G|G D7|G")]
song(id='macdonald',title='Old MacDonald Had a Farm',short='Old MacDonald',vi='Nông trại vui',meter=4,unit=60/118,key=1,art=['cow','duck','pig'],feel='country',lines=mac)
song(id='rain',title='Rain, Rain, Go Away',short='Rain, Rain',vi='Mưa ơi, tạnh đi',meter=4,unit=60/108,key=2,art=['rain','umbrella','raincoat'],feel='bounce',lines=[
 ("Rain, rain, go away,","Mưa ơi, mưa ơi, tạnh đi nhé,","G2 E2|G G E2","C|C"),
 ("Come again another day.","Hôm khác hãy quay lại nha.","G G E A|G G E2","C|C"),
 ("Little children want to play,","Các bạn nhỏ muốn đi chơi,","F F D D|F F D2","G7|G7"),
 ("Rain, rain, go away!","Mưa ơi, mưa ơi, tạnh đi nhé!","(G F) (E D)|E C C2","C G7|C"),
 ("Rain, rain, go to Spain,","Mưa ơi, mưa ơi, sang Tây Ban Nha đi,","G2 E2|G G E2","C|C"),
 ("Never show your face again.","Đừng ló mặt ra nữa nhé.","G G E A|G G E2","C|C"),
 ("Little children want to play,","Các bạn nhỏ muốn đi chơi,","F F D D|F F D2","G7|G7"),
 ("Rain, rain, go away!","Mưa ơi, mưa ơi, tạnh đi nhé!","(G F) (E D)|E C C2","C G7|C")])
song(id='sheep',title='Baa, Baa, Black Sheep',short='Black Sheep',vi='Chú cừu đen',meter=4,unit=60/96,key=0,art=['sheep','bag','boy'],feel='bounce',lines=[
 ("Baa, baa, black sheep, have you any wool?","Be be cừu đen ơi, bạn có len không?","C C G G|A/ B/ c/ A/ G2","C C|F C"),
 ("Yes sir, yes sir, three bags full.","Dạ có ạ, ba túi đầy ắp luôn.","F F E E|D D C2","F C|G7 C"),
 ("One for the master, one for the dame,","Một túi cho ông chủ, một túi cho bà chủ,","G G/ G/ F F|E E/ E/ D3/2 z/","C F|C G7"),
 ("And one for the little boy who lives down the lane.","Và một túi cho cậu bé ở cuối ngõ.","<G/|G G/ G/ F/ G/ A/ F/|E D/ D/ C2","C F|G7 C"),
 ("Baa, baa, black sheep, have you any wool?","Be be cừu đen ơi, bạn có len không?","C C G G|A/ B/ c/ A/ G2","C C|F C"),
 ("Yes sir, yes sir, three bags full.","Dạ có ạ, ba túi đầy ắp luôn.","F F E E|D D C2","F C|G7 C")])
R=[("Row, row, row your boat,","Chèo, chèo, chèo thuyền đi nào,","C3 C3|C2 D E3","C|C"),
 ("Gently down the stream,","Nhẹ nhàng xuôi theo dòng suối,","E2 D E2 F|G6","C|C"),
 ("Merrily, merrily, merrily, merrily,","Vui ghê, vui ghê, vui ghê, vui ghê,","c c c G G G|E E E C C C","C|C"),
 ("Life is but a dream.","Cuộc sống đẹp như giấc mơ.","G2 F E2 D|C6","G7|C")]
song(id='boat',title='Row, Row, Row Your Boat',short='Row Your Boat',vi='Chèo thuyền',meter=6,unit=60/108/3*1.0*1.6,key=0,art=['boat','puddle','dream'],feel='waltz',lines=R+R)
song(id='lamb',title='Mary Had a Little Lamb',short="Mary's Lamb",vi='Cừu của Mary',meter=4,unit=60/116,key=3,art=['sheep','snowy','go_to_school'],feel='country',lines=[
 ("Mary had a little lamb, little lamb, little lamb,","Mary có một chú cừu nhỏ, cừu nhỏ, cừu nhỏ,","E3/2 D/ C D|E E E2|D D D2|E G G2","C|C|G7|C"),
 ("Mary had a little lamb, its fleece was white as snow.","Mary có một chú cừu nhỏ, lông trắng như tuyết.","E3/2 D/ C D|E E E E|D D E D|C4","C|C|G7|C"),
 ("Ev'rywhere that Mary went, Mary went, Mary went,","Mary đi tới đâu, tới đâu, tới đâu,","E3/2 D/ C D|E E E2|D D D2|E G G2","C|C|G7|C"),
 ("Ev'rywhere that Mary went, the lamb was sure to go.","Mary đi tới đâu, cừu nhỏ theo tới đó.","E3/2 D/ C D|E E E E|D D E D|C3 z","C|C|G7|C"),
 ("He followed her to school one day, school one day, school one day,","Một hôm cừu theo cô bé đến trường, đến trường, đến trường,","<C|E3/2 D/ C D|E E E2|D D D2|E G G z","C|C|G7|C"),
 ("He followed her to school one day, that was against the rule.","Một hôm cừu theo cô bé đến trường, trái nội quy mất rồi.","<C|E3/2 D/ C D|E E E E|D D E D|C4","C|C|G7|C")])
P['that_']=['ðˌæt']
W4=[]
for a,b in(('wash our face','rửa mặt'),('brush our teeth','đánh răng'),('comb our hair','chải tóc'),('go to school','đi học')):
    W4+=[(f"This is the way we {a}, {a}, {a},",f"Đây là cách bọn mình {b}, {b}, {b},","G G G G2 B|d2 B G3|A2 A A3|^F2 E D3","G|G|D7|D7"),
         (f"This is the way we {a}, so early in the morning.",f"Đây là cách bọn mình {b}, vào buổi sáng sớm.","G G G G2 B|d2 B G2 G|A2 A D2 D|G3 G3","G|G|D7|G")]
song(id='this_way',title='This Is the Way',short='This Is the Way',vi='Buổi sáng của bé',meter=6,unit=.235,key=-1,art=['wash_hands','toothbrush','go_to_school'],feel='waltz',lines=W4)
O=[]
for n,w,vn,vw in(('one','thumb','một','ngón cái của tớ'),('two','shoe','hai','chiếc giày của tớ'),('three','knee','ba','đầu gối của tớ'),('four','door','bốn','cánh cửa nhà tớ'),('five','hive','năm','tổ ong của tớ')):
    O+=[(f"This old man, he played {n},",f"Ông lão này gõ nhịp số {vn},","G E G2|G E G2","C|C"),
        (f"He played knick-knack on my {w}.",f"Ông gõ lách cách lên {vw}.","A G F E|D E F z","F|G7"),
        ("With a knick-knack, paddy whack, give a dog a bone,","Lách ca lách cách, cho chú chó khúc xương,","<E/ F/|G C C/ C/ C|C/ D/ E/ F/ G2","C|C"),
        ("This old man came rolling home.","Ông lão lăn tròn về nhà.","G D D F|E D C2","G7|G7 C")]
song(id='old_man',title='This Old Man',short='This Old Man',vi='Ông lão đếm số',meter=4,unit=60/120,key=2,art=['drum','shoes','dog'],feel='march',lines=O)
B=[]
for k in range(6):
    let=['clap']*k+list('BINGO')[k:]
    shown='-'.join('👏' if x=='clap' else x for x in let)
    B+=[("There was a farmer had a dog,","Có bác nông dân nuôi một chú chó,","<D/|G/ G/ D/ D/ E/ E/ D/","G C"),
        ("And Bingo was his name-o!","Và Bingo là tên của chú!","<D/|G/ G/ A/ A/ B G","G G"),
        (f"{shown}, {shown}, {shown},","Đánh vần tên chú: B-I-N-G-O!" if not k else f"Vỗ tay thay cho {k} chữ đầu nhé!","B B c/ c/ c|A A B/ B/ B|G G A/ A/ A/ z/","G C|D7 G|C D7"),
        ("And Bingo was his name-o!","Và Bingo là tên của chú!","<G/|^F/ D/ E/ ^F/ G G/ z/","D7 G")]
song(id='bingo',title='Bingo',short='Bingo',vi='Chú chó Bingo',meter=4,unit=60/100,key=0,art=['dog','farmer','clap'],feel='country',lines=B)
song(id='jingle',title='Jingle Bells',short='Jingle Bells',vi='Chuông ngân',meter=4,unit=60/142,key=5,art=['christmas','reindeer','santa'],feel='sleigh',lines=[
 ("Dashing through the snow, in a one-horse open sleigh,","Lướt băng băng qua tuyết, trên chiếc xe một ngựa kéo,","G, E D C|G,3 G,/ G,/|G, E D C|A,3 z","C|C|C|F"),
 ("O'er the fields we go, laughing all the way.","Băng qua cánh đồng, cười vang suốt chặng đường.","A, F E D|B,3 z|G G F D|E3 z","F|G7|G7|C"),
 ("Bells on bobtail ring, making spirits bright,","Chuông trên đuôi ngựa reo, làm lòng ai cũng vui,","G, E D C|G,3 z|G, E D C|A,3 z","C|C|C|F"),
 ("What fun it is to ride and sing a sleighing song tonight!","Vui biết mấy khi vừa đi xe vừa hát đêm nay!","<A,|A, F E D|G G G G|A G F D|C2 z z","F|G7|G7|C"),
 ("Jingle bells, jingle bells, jingle all the way!","Chuông ngân vang, chuông ngân vang, ngân suốt đường đi!","E E E2|E E E2|E G C3/2 D/|E3 z","C|C|C|C"),
 ("Oh, what fun it is to ride in a one-horse open sleigh!","Ôi, vui biết mấy khi đi trên chiếc xe một ngựa kéo!","F F F3/2 F/|F E E E/ E/|E D D E|D3 z","F|C|D7|G7"),
 ("Jingle bells, jingle bells, jingle all the way!","Chuông ngân vang, chuông ngân vang, ngân suốt đường đi!","E E E2|E E E2|E G C3/2 D/|E3 z","C|C|C|C"),
 ("Oh, what fun it is to ride in a one-horse open sleigh!","Ôi, vui biết mấy khi đi trên chiếc xe một ngựa kéo!","F F F3/2 F/|F E E E/ E/|G G F D|C4","F|C|G7|C")])
BASE=dict(C=60,D=62,E=64,F=65,G=67,A=69,B=71,c=72,d=74,e=76,f=77,g=79)
def note(t):
    m=re.fullmatch(r"(\^?)([A-Ga-gz])(,?)(\d*)(?:/(\d*))?",t);assert m,t
    n=Fr(int(m[4] or 1));
    if '/' in t: n/=int(m[5] or 2)
    if m[2]=='z': return None,n
    return BASE[m[2]]+(1 if m[1] else 0)-(12 if m[3] else 0),n
def parse(abc):
    """-> pickup length, list of bars lengths, list of syllable note groups (None = rest)"""
    bars=abc.split('|');pick=Fr(0);groups=[];lens=[]
    for b in bars:
        p=b.startswith('<');b=b.lstrip('<');L=Fr(0)
        for t in re.findall(r"\([^)]*\)|\S+",b):
            g=[note(x) for x in t.strip('()').split()];L+=sum(n for _,n in g);groups.append(g)
        if p: pick=L
        else: lens.append(L)
    return pick,lens,groups
def notes(l):
    return [((x or ''),[(mm,float(n)) for mm,n in g]) for _,x,g in l['seq']]
def sung(l,song):
    import re
    t=l['en'].replace("ev'rywhere",'everywhere').replace("Ev'rywhere",'everywhere').replace('👏','')
    return t
def words(text):
    out=[]
    for m in re.finditer(r"[A-Za-z']+|👏",text): out.append((m.start(),m.end(),m.group()))
    return out
def pron(w,song,prev=None):
    if w=='👏': return ['*']
    if len(w)==1 and w.isupper() and (song in('abc','bingo') or w in 'EO' or (w=='I' and prev in('E',))): return P[w]
    if w=='Cs': return P['Cs']
    k=w.lower()
    if k=='o' : return P['O']
    return P[k]
def build():
    out=[]
    for s in S:
        L=[]
        for text,vi,abc,ch in s['lines']:
            pick,lens,gr=parse(abc);ws=words(text);syl=[];pv=None
            for i,(a,b,w) in enumerate(ws):
                p=pron(w,s['id'],pv);pv=w
                for j,x in enumerate(p): syl.append((i,(' ' if j==0 and i else '')+x))
            real=[g for g in gr if not(len(g)==1 and g[0][0] is None)]
            assert len(real)==len(syl),(s['id'],text,len(real),len(syl),[x for _,x in syl])
            it=iter(syl);seq=[]
            for g in gr:
                if len(g)==1 and g[0][0] is None: seq.append((None,None,g))
                else: w,x=next(it);seq.append((w,x,g))
            L.append(dict(en=text,vi=vi,words=[(a,b) for a,b,_ in ws],pick=pick,bars=lens,seq=seq,chords=[c.split() for c in ch.split('|')]))
        for l in L: assert len(l['bars'])==len(l['chords']),(s['id'],l['en'])
        # bars must be full once the pickup of the next line is counted
        m=s['meter'];tot=Fr(0)
        for i,l in enumerate(L):
            body=sum(l['bars']);nx=L[i+1]['pick'] if i+1<len(L) else Fr(0)
            for b in l['bars'][:-1]: assert b==m,(s['id'],l['en'],l['bars'])
            last=l['bars'][-1]
            tail=0
            if l['seq'][-1][0] is None: tail=sum(n for _,n in l['seq'][-1][2])
            if not (last+nx==m or (last==m and tail>=nx)): raise AssertionError((s['id'],l['en'],l['bars'],nx))
        out.append(dict(s,L=L))
    return out
if __name__=='__main__':
    for s in build():
        t=sum(float(sum(l['bars'])) for l in s['L']);ms=[m+s['key'] for l in s['L'] for _,_,g in l['seq'] for m,_ in g if m]
        print(s['id'],len(s['L']),'lines',round(t*s['unit'],1),'s range',min(ms),max(ms),'unit',round(s['unit'],3))
