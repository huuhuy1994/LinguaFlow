from mapping import *
def firstnoun(w):
    s=senses(w,'n'); return s[0] if s else None
STOP=set('sự cái con cây người (từ mỹ,nghĩa mỹ) loài một các của để và có làm được bị cho như ở trong ra vào tính việc thuộc đồ vật bằng hay là những không cũng số ít nhiều kiểu loại thứ chiếc quả'.split())
def toks(vi):
    v=re.sub(r'\([^)]*\)',' ',vi.lower()); first=' ; '.join(v.split(';')[:3]); return [t for t in re.findall(r'[a-zà-ỹđ]+',first) if t not in STOP]
def grams(vi):
    t=toks(vi); return set(zip(t,t[1:]))|({(t[0],)} if len(t)==1 else set())
VI={}
for i,en,vi,pos,tier,vs,tp in ROW: VI.setdefault(en.lower(),[]).append(vi)
def shares(a,b):
    ta=set(x for v in VI.get(a,[]) for x in toks(v)); tb=set(x for v in VI.get(b,[]) for x in toks(v)); return bool(ta&tb)
VIEXC=set('person badger bowler groom mail marker medium noodle pram ray shower steamer undress jumper trolley lighter captain fan what southern wagon bug partner vest'.split())
SYNEXC=set('cod cub devil jug van yarn zip spell rake quail slug stroller runner shrew shrimp skunk tart mixer game low lovely mini pitch plain pressure pretty brook body crush challenge chair capital cherry cute false fit foggy force guide jet kid limit master mood negative mask note outfit printer storm roundabout scroll saucer special settee stress struck thread through tire trend undress waste wearing wink rise pitch portion insert motorway deliver green_light smith hail'.split())
WEXC=set('earing lives crimson clang clangour clank campy beget begetter snog c essay still mean well single being infix pike rage roseate sign-language murphy minor hale tantrum conniption pin-up moo'.split())
# 1) dạng biến đổi
INF={}
def base_of(w):
    c=[]
    if w.endswith('ies'): c.append(w[:-3]+'y')
    if w.endswith('es'): c.append(w[:-2])
    if w.endswith('s') and not w.endswith('ss'): c.append(w[:-1])
    for suf in('ed','ing'):
        if w.endswith(suf) and len(w)>len(suf)+2:
            b=w[:-len(suf)]; c+= [b,b+'e']+([b[:-1]] if len(b)>2 and b[-1]==b[-2] else [])
    return c
# 2) đồng nghĩa: cùng nhóm nghĩa đầu tiên trong WordNet
syn_of=collections.defaultdict(list)
for w in BASE:
    for pos in 'nvar':
        s=senses(w,pos)
        if s: syn_of[s[0]].append(w)
E=dict(BASE); why={}
words=[r[1].lower() for r in ROW]
for i,en,vi,pos,tier,vs,tp in ROW:
    w=en.lower()
    if w in E or w in WEXC: continue
    for b in base_of(w):
        if b in BASE and (shares(w,b) or '“'+b+'”' in vi): E[w]=BASE[b]; why[w]=('biến đổi',b); break
    if w in E: continue
    done=False
    for ps in 'nvar':
        s=senses(w,ps)
        if not s: continue
        for b in syn_of.get(s[0],[]):
            if b in SYNEXC: continue
            if shares(w,b): E[w]=BASE[b]; why[w]=('đồng nghĩa',b); done=True; break
        if done: break
# 3) cùng nghĩa tiếng Việt đầu tiên
def head(vi):
    v=re.sub(r'\([^)]*\)','',vi.lower()); return re.sub(r'\s+',' ',re.split('[;,]',v)[0]).strip()
hv=collections.defaultdict(list)
for w in BASE:
    for v in VI.get(w,[]):
        h=head(v)
        if len(h.split())>=2: hv[h].append(w)
for i,en,vi,pos,tier,vs,tp in ROW:
    w=en.lower()
    if w in E or w in WEXC: continue
    h=head(vi); b=[x for x in hv.get(h,[]) if x not in VIEXC]
    if b and re.match(r'^(con|cây|quả|cái|chim|cá|hoa|xe|đàn|kèn|bánh|máy|mũ|áo|quần|giày|tàu|thuyền|bệnh|môn|người|thợ|nhà|tủ|bàn|ghế|đèn|dao|súng|rau|củ|hạt|sao|màu) ',h+' '): E[w]=BASE[b[0]]; why[w]=('cùng nghĩa Việt',b[0])
# 4) cùng loài: lần lên từ cha trong WordNet, chỉ nhận khi nghĩa tiếng Việt cũng nói đúng loại đó
CUE={'noun.animal':r'động vật|\b(con|loài|cá|chim|sâu|bọ|giống|chó|ngựa|bò|gà|vịt|rắn|khỉ|bướm|ốc|tôm|cua|ong|kiến|chuột|mèo|cừu|dê|lợn|thú|muỗi|ruồi|nhện)\b',
'noun.plant':r'thực vật|\b(cây|hoa|quả|cỏ|rau|nấm|gỗ|lá|củ|hạt|đậu|lúa|cúc|lan|thông|dương xỉ|rêu)\b',
'noun.food':r'\b(bánh|món|thịt|kẹo|nước|rượu|xúp|quả|rau|sữa|phó mát|pho mát|cá|trà|chè|mứt|đường|bơ|thức ăn|đồ uống|đồ ăn|gia vị|nước xốt|dầu|muối|cà phê|xúc xích|bia|bữa)\b',
'noun.body':r'giải phẫu|\b(xương|cơ|tay|chân|mắt|mũi|tai|đầu|bụng|ngực|da|tóc|lông|răng|tim|gan|phổi|ruột|não|dây thần kinh|tuyến|động mạch|tĩnh mạch|mạch|họng|cổ|móng)\b',
'noun.person':r'\b(người|nhà|thợ|kẻ|bà|ông|cô|anh|em|lính|vua|chúa|đứa|diễn viên|học trò|học sinh|thầy|bác sĩ|kỹ sư|quan|tướng|thuyền trưởng|đầu bếp|ca sĩ|nhạc sĩ|hoạ sĩ|nhân viên|chuyên gia|tay|nữ|sĩ quan|cầu thủ|vận động viên|thành viên|hội viên)\b',
'noun.artifact':r'\b(cái|máy|đồ|áo|quần|mũ|nón|giày|dép|ủng|nhà|phòng|xe|tàu|thuyền|xuồng|súng|dao|đàn|kèn|trống|sáo|bàn|ghế|giường|tủ|đèn|vải|lụa|len|toà|dụng cụ|thiết bị|chiếc|hộp|thùng|bình|chai|lọ|cốc|bát|đĩa|búa|rìu|cưa|kìm|đường|cầu|cửa|chăn|màn|thảm|tượng|tranh|gươm|kiếm|khăn|găng|túi|ví|lều|trại|bến|lâu đài|nhà thờ|đồng hồ|kính|ống|dây|khoá|nồi|chảo|lò|bếp|công cụ|vũ khí|nhạc khí|nhạc cụ|máy bay)\b',
'noun.object':r'\b(sông|núi|đồi|biển|hồ|đảo|sao|hành tinh|đá|vịnh|thung lũng|bãi|bờ|mỏm|vách|đất|rừng|ao|đầm|hang|suối|ngọc|kim cương)\b',
'noun.act':r'thể thao|\b(môn|trò|điệu|sự|việc|cuộc|nghề|bệnh)\b','noun.state':r'y học|\b(bệnh|chứng|sự|tình trạng)\b','noun.substance':r'hoá học|\b(chất|đá|kim loại|thuốc|gỗ|dầu|khí|nước|bột)\b','noun.communication':r'\b(sách|bài|thư|tờ|báo|phim|nhạc|vở|truyện|tiếng|chữ|sự|lời|giấy)\b','noun.phenomenon':r'\b(gió|bão|mưa|tuyết|sấm|chớp|ánh|sương|sự|hiện tượng)\b','noun.possession':r'\b(tiền|đồng|của|khoản)\b','noun.shape':r'toán học|\b(hình|đường|khối)\b','noun.event':r'\b(sự|cuộc|trận|lễ|hội)\b','noun.time':r'\b(ngày|giờ|tháng|năm|mùa|thời|buổi)\b'}
PIC={}
GENERIC=set('someone somebody everyone everybody nobody something nothing toy_ person individual human animal thing object plant food act action body event structure equipment clothing clothes work material device tool building vehicle adult man woman men women group part state time place area land line set way form unit part public leader worker male female creation covering container area region location land message measure number quality change process property feeling attribute idea shape sign subject content word possession artifact system service activity game disease illness movement creature container article text document writing publication book instrument substance liquid native material matter chemical military force power drug cause element sound condition cell being organization institution line point unit figure piece section'.split())
for w,k in BASE.items():
    s=senses(w,'n')
    if s and s[0] not in PIC and w not in GENERIC: PIC[s[0]]=w
KEEPGEN={'bird','fish','dog','horse','flower','tree','insect','beetle','butterfly','snake','fruit','vegetable','bread','cake','cheese','boat','ship','hat','dress','coat','shoe','sword','drum','guitar','rock','gem','star','mountain','river','dance','sport'}
BADREL=set()
R={}
def climb(s,limit):
    d=0; seen={s}; cur=[s]
    while cur and d<=limit:
        for c in cur:
            if d>0 and c in PIC: return PIC[c],d
        nx=[]
        for c in cur:
            for h in hyper(c):
                if h not in seen: seen.add(h); nx.append(h)
        cur=nx; d+=1
    return None
LIM={'noun.animal':7,'noun.plant':7,'noun.food':4,'noun.artifact':3,'noun.person':2,'noun.body':3,'noun.object':3,'noun.act':2,'noun.state':2}
for i,en,vi,pos,tier,vs,tp in ROW:
    w=en.lower()
    if w in E or tier==1: continue
    for s in senses(w,'n')[:2]:
        lex=SYN[s][0]
        if lex not in CUE or not re.search(CUE[lex],vi.lower().split(';')[0]): continue
        r=climb(s,LIM.get(lex,1))
        if r and r[0] not in BADREL: R[w]=r[0]
        break
RLEX={'noun.animal','noun.plant','noun.food','noun.body','noun.artifact','noun.object','noun.person'}
RBASEX=set('stupid silly nobody need well conclusion fat fold solid portion standing white equal professional religious existence user expert speaker job carnivore partner have character representative young have housing protection surface practice black american muslim block accessory fabric2 cutlery shelter housing project treat start ground feed music help appeal wind heading decoration creation display support connection base cover cost blossom scroll platform passenger2 discovery break picture communication hold owner candidate citizen ancestor customer assistant employee ruler officer guard'.split())-{'customer','assistant','employee','ruler','officer','guard','citizen','owner','cutlery'}
for w in list(R):
    s=[x for x in senses(w,'n')[:2] if SYN[x][0] in RLEX]
    if not s or R[w] in RBASEX: R.pop(w)
# 5) nhãn lĩnh vực và loại nghĩa -> biểu tượng nhỏ trên ô chữ cái
TOP=[(r'động vật học|\bđộng vật\b','paw_prints'),(r'thực vật học|\bthực vật\b','plant'),(r'\(y học\)|dược học|bệnh lý|thú y','stethoscope'),(r'giải phẫu|sinh vật|sinh học','brain'),(r'quân sự','military'),(r'âm nhạc','music'),(r'toán học|\btoán\b|hình học|số học','math'),(r'hoá học|hóa học','chemical'),(r'pháp lý|luật','law'),(r'hàng hải','anchor'),(r'thể dục|thể thao|bóng đá|đánh bài|đánh cờ','sport'),(r'vật lý|\(lý\)','atom'),(r'điện học|\bđiện\b','electric'),(r'thiên văn','planets'),(r'\(tech\)|tin học|máy tính','computer_tech'),(r'\(econ\)|kinh tế|thương nghiệp|tài chính|kế toán','economy'),(r'kỹ thuật|cơ khí|ngành in|ngành mỏ|nghành|ngành dệt','setting'),(r'tôn giáo|kinh thánh|nhà thờ|giáo hội','religion'),(r'kiến trúc|xây dựng','architecture'),(r'địa lý|địa chất|khoáng','rock'),(r'triết học|tâm lý','mind'),(r'ngôn ngữ|văn học|thơ ca|văn chương','literature'),(r'ngành đường sắt','railway'),(r'hàng không','airplane'),(r'nông nghiệp','tractor'),(r'chính trị|ngoại giao','politics'),(r'sử học|khảo cổ|cổ hy lạp|cổ la mã','historical'),(r'sân khấu|điện ảnh','stage'),(r'nghệ thuật|hội hoạ','art'),(r'ngành nấu ăn|nấu ăn|món ăn','cook_food')]
LEXT={'noun.animal':'paw_prints','noun.plant':'plant','noun.food':'food','noun.body':'body','noun.person':'person','noun.artifact':'object','noun.object':'land','noun.location':'location','noun.group':'group','noun.time':'time','noun.state':'mood','noun.act':'action','noun.event':'event','noun.feeling':'emotional','noun.cognition':'idea','noun.communication':'conversation','noun.attribute':'design','noun.quantity':'number','noun.possession':'money','noun.shape':'shape','noun.substance':'chemical','noun.phenomenon':'weather','noun.process':'process','noun.motive':'idea','noun.relation':'link',
'verb.motion':'movement','verb.communication':'speak','verb.cognition':'think','verb.contact':'use','verb.creation':'create','verb.change':'change','verb.body':'body','verb.emotion':'emotional','verb.perception':'eye','verb.possession':'give','verb.social':'group','verb.stative':'balance','verb.consumption':'eat','verb.competition':'trophy','verb.weather':'weather'}
VIT=[(r'^(người|kẻ|nhà|thợ|bà|ông|cô|anh)\b','person'),(r'^(cây|hoa|quả|cỏ)\b','plant'),(r'^(con|chim|cá)\b','paw_prints'),(r'^(máy|thiết bị)\b','setting'),(r'^(cái|đồ|bộ|hộp|túi|dụng cụ|áo|quần)\b','object'),(r'^bệnh\b','stethoscope'),(r'^sự\b','action')]
if __name__=='__main__':
    print(len(BASE),len(E)); c=collections.Counter(v[0] for v in why.values()); print(c)
    import random; random.seed(4)
    print('cùng loài',len(R)); cc=collections.Counter(R.values()); print(len(cc)); g=collections.defaultdict(list)
    for w,b in R.items(): g[b].append(w)
    for b,n in cc.most_common(330): print(f"{b}:{n}({','.join(random.sample(g[b],min(4,n)))})",end='; ')
    raise SystemExit
    for k in c:
        l=[(w,v[1],VI[w][0][:34]) for w,v in why.items() if v[0]==k]; print('\n##',k); print('; '.join(f'{a}→{b} ({v})' for a,b,v in random.sample(l,min(110,len(l)))))
