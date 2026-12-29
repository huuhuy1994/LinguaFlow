import re,math,zlib,colorsys,glob
from PIL import Image,ImageDraw,ImageFont,ImageFilter
import os
import icons
from paths import REPO,WORK,HERE,MODULES
S=320
FONT=sorted(glob.glob(REPO+'app/src/main/res/font/*.ttf'))
FB=[f for f in FONT if 'bold' in f.lower()] or FONT
def font(sz): return ImageFont.truetype(FB[0],sz)
def split_ops(s):
    """-> [(op,token)]"""
    out=[];op='';i=0;tok=''
    while i<len(s):
        c=s[i]
        if c=='"':
            j=s.index('"',i+1); tok+=s[i:j+1]; i=j+1; continue
        if c in '+>^' : out.append((op,tok)); tok='';op=c;i+=1;continue
        tok+=c;i+=1
    out.append((op,tok)); return out
def alts(s):
    if s.startswith('month:'): return [s]
    r=[];q=False;t=''
    for c in s:
        if c=='"': q=not q
        if c=='|' and not q: r.append(t);t=''
        else: t+=c
    return r+[t]
def norm(tok):
    """token -> (kind,value,count,cross)"""
    cross=tok.endswith('/'); tok=tok.rstrip('/')
    m=re.match(r'^(.*)\*(\d+)$',tok); n=1
    if m and '"' not in tok: tok,n=m.group(1),int(m.group(2))
    if tok.startswith('m:"') or tok.startswith('"'): return ('text',tok[tok.index('"')+1:-1],n,cross)
    if tok.startswith(('month:','ord:','clock:')): return (tok.split(':')[0],tok.split(':',1)[1],n,cross)
    if tok=='infinity': tok='f:infinity'
    if tok=='exclamation': tok='f:red-exclamation-mark'
    if tok=='back-arrow': tok='f:left-arrow'
    if tok=='plus': return ('text','+',1,cross)
    if not re.match(r'^(m|o|n|c|f|flag|w):',tok): tok='f:'+tok
    return ('icon',tok,n,cross)
def refs(spec):
    out=[]
    if spec.startswith('month:'): return ['f:'+spec.split('|')[2]]
    for op,t in split_ops(spec):
        k,v,n,x=norm(t)
        if k=='icon': out.append(v)
    return out
def ok(spec): return all(icons.exists(r) or r.startswith('w:') for r in refs(spec))
def choose(line):
    for a in alts(line):
        if ok(a): return a
    return None
def trim(im):
    b=im.getbbox(); return im.crop(b) if b else im
def fit(im,box):
    im=trim(im); r=min(box/im.width,box/im.height); return im.resize((max(1,round(im.width*r)),max(1,round(im.height*r))),Image.LANCZOS)
def text_img(t,color='#1D4ED8',sz=200):
    f=font(sz); d=ImageDraw.Draw(Image.new('RGBA',(8,8))); b=d.textbbox((0,0),t,font=f,stroke_width=10)
    im=Image.new('RGBA',(b[2]-b[0]+8,b[3]-b[1]+8),(0,0,0,0)); ImageDraw.Draw(im).text((4-b[0],4-b[1]),t,font=f,fill=color,stroke_width=10,stroke_fill='white'); return im
def month_img(v):
    name,num,ic=v.split('|')
    im=Image.new('RGBA',(300,300),(0,0,0,0)); d=ImageDraw.Draw(im)
    d.rounded_rectangle((14,20,286,290),34,fill='#FFFFFF',outline='#CBD5E1',width=5)
    d.rounded_rectangle((14,20,286,108),34,fill='#EF4444'); d.rectangle((14,70,286,108),fill='#EF4444')
    d.text((150,64),name,font=font(64),fill='white',anchor='mm')
    d.text((96,200),num,font=font(120 if len(num)<2 else 96),fill='#1E293B',anchor='mm')
    i=fit(Image.open(icons.png('f:'+ic)).convert('RGBA'),116); im.alpha_composite(i,(214-i.width//2,200-i.height//2))
    for x in (80,220): d.rounded_rectangle((x-9,4,x+9,44),9,fill='#64748B')
    return im
def ord_img(v):
    im=Image.new('RGBA',(300,300),(0,0,0,0)); d=ImageDraw.Draw(im)
    d.polygon([(90,10),(150,120),(210,10)],fill='#3B82F6'); d.ellipse((40,60,260,280),fill='#F59E0B'); d.ellipse((58,78,242,262),fill='#FDE68A')
    d.text((150,172),v,font=font(84 if len(v)<4 else 70),fill='#92400E',anchor='mm'); return im
def clock_img(h):
    h=int(h); im=Image.new('RGBA',(300,300),(0,0,0,0)); d=ImageDraw.Draw(im)
    d.ellipse((12,12,288,288),fill='#3B82F6'); d.ellipse((34,34,266,266),fill='white')
    for k in range(1,13):
        a=math.radians(k*30-90); d.text((150+92*math.cos(a),150+92*math.sin(a)),str(k),font=font(32),fill='#1E293B',anchor='mm')
    a=math.radians(h*30-90); d.line((150,150,150+56*math.cos(a),150+56*math.sin(a)),fill='#EF4444',width=14); d.line((150,150,150,76),fill='#1E293B',width=9); d.ellipse((138,138,162,162),fill='#1E293B'); return im
def element(tok):
    k,v,n,x=norm(tok)
    if k=='text': im=text_img(v)
    elif k=='ord': im=ord_img(v)
    elif k=='clock': im=clock_img(v)
    elif v.startswith('w:'): im=Image.open(WORK+f'art/{v[2:]}.webp').convert('RGBA')
    else: im=Image.open(icons.png(v)).convert('RGBA')
    if n>1:
        cols=2 if n<=4 else 3 if n<=9 else 4
        if n==3: pos=[(150,80),(80,215),(220,215)];cell=140
        elif n==5: pos=[(75,75),(225,75),(150,155),(75,235),(225,235)];cell=100
        else:
            rows=math.ceil(n/cols);cell=int(300/max(cols,rows)); pos=[(cell*(i%cols+.5)+(300-cell*cols)/2,cell*(i//cols+.5)+(300-cell*rows)/2) for i in range(n)]
        g=Image.new('RGBA',(300,300),(0,0,0,0)); i=fit(im,int(cell*.94))
        for a,b in pos: g.alpha_composite(i,(int(a-i.width/2),int(b-i.height/2)))
        im=g
    if x:
        im=fit(im,300); d=ImageDraw.Draw(im); w,h=im.size; d.line((w*.12,h*.88,w*.88,h*.12),fill='white',width=34); d.line((w*.12,h*.88,w*.88,h*.12),fill='#EF4444',width=22)
    return im
def background(key):
    h=(zlib.crc32(key.encode())%12)/12
    def c(s,v): return tuple(round(255*x) for x in colorsys.hsv_to_rgb(h,s,v))
    a,b=c(.10,1.0),c(.26,.985); g=Image.new('RGB',(1,S))
    for y in range(S):
        t=y/(S-1); g.putpixel((0,y),tuple(round(p+(q-p)*t) for p,q in zip(a,b)))
    return g.resize((S,S))
def paste(canvas,im,cx,cy,shadow=True):
    if shadow:
        sh=Image.new('L',canvas.size,0); sh.paste(im.getchannel('A').point(lambda v:int(v*.28)),(int(cx-im.width/2),int(cy-im.height/2)+6)); sh=sh.filter(ImageFilter.GaussianBlur(5))
        canvas.paste((30,41,80),(0,0),sh)
    canvas.paste(im,(int(cx-im.width/2),int(cy-im.height/2)),im)
def compose(key,spec):
    c=background(key)
    if spec.startswith('month:'): paste(c,fit(month_img(spec[6:]),256),S/2,S/2); return c
    ps=split_ops(spec); els=[(op,element(t)) for op,t in ps]
    main=[e for e in els if e[0] in('','+','>')]; badges=[e for e in els if e[0]=='^']
    n=len(main)
    if n==1: paste(c,fit(main[0][1],250 if not badges else 232),S/2-(14 if badges else 0),S/2-(12 if badges else 0))
    elif n==2 and main[1][0]=='>':
        paste(c,fit(main[0][1],128),76,S/2); paste(c,fit(main[1][1],128),244,S/2)
        d=ImageDraw.Draw(c); d.line((144,S/2,164,S/2),fill='#2563EB',width=12); d.polygon([(162,S/2-17),(184,S/2),(162,S/2+17)],fill='#2563EB')
    elif n==2: paste(c,fit(main[0][1],168),104,122); paste(c,fit(main[1][1],168),216,202)
    elif n==3 and any(o=='>' for o,_ in main):
        for (o,e),x in zip(main,(60,160,260)): paste(c,fit(e,92),x,S/2)
        d=ImageDraw.Draw(c)
        for x in (110,210): d.polygon([(x-8,S/2-13),(x+9,S/2),(x-8,S/2+13)],fill='#2563EB')
    elif n==3 and ps[1][1] in('plus','m:"or"','left-right-arrow'):
        paste(c,fit(main[0][1],124),74,S/2); paste(c,fit(main[1][1],54),S/2,S/2); paste(c,fit(main[2][1],124),246,S/2)
    else:
        for (o,e),(x,y) in zip(main,((160,96),(92,216),(228,216))): paste(c,fit(e,140),x,y)
    for i,(o,e) in enumerate(badges[:2]): paste(c,fit(e,118),(242,72)[i],(236,84)[i])
    return c

# ---- vài hình tự vẽ và cảnh vị trí
SVG={
'fence':'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 300 300"><g stroke="#8A5A2B" stroke-width="5" stroke-linejoin="round"><rect x="14" y="120" width="272" height="26" rx="6" fill="#D9A066"/><rect x="14" y="206" width="272" height="26" rx="6" fill="#D9A066"/>'+''.join(f'<path d="M{x} 280V82l24-30 24 30v198z" fill="#EFC08A"/>' for x in (22,90,158,226))+'</g></svg>',
'top':'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 300 300"><defs><linearGradient id="a" x1="0" x2="1"><stop offset="0" stop-color="#FF6B6B"/><stop offset="1" stop-color="#D61F69"/></linearGradient><linearGradient id="b" x1="0" x2="1"><stop offset="0" stop-color="#FFE08A"/><stop offset="1" stop-color="#F59E0B"/></linearGradient></defs><g transform="rotate(12 150 150)"><rect x="140" y="18" width="20" height="62" rx="9" fill="#8B5E34"/><path d="M40 118q110-74 220 0-10 40-46 70H86q-36-30-46-70z" fill="url(#a)"/><path d="M58 150h184q-10 20-28 38H86q-18-18-28-38z" fill="url(#b)"/><path d="M86 188h128l-56 74h-16z" fill="#3B82F6"/><path d="M142 262h16l-8 24z" fill="#475569"/></g><g fill="none" stroke="#94A3B8" stroke-width="7" stroke-linecap="round"><path d="M22 214q14 26 40 36"/><path d="M278 184q-6 30-28 48"/></g></svg>',
'triceratops':'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 320 300"><defs><linearGradient id="g" y2="1" x2="0"><stop offset="0" stop-color="#5DD39E"/><stop offset="1" stop-color="#2F9E6E"/></linearGradient></defs><path d="M176 98q70-6 104 44 18 30 34 62-34 0-54-22v78h-40v-44h-60v44h-40v-70z" fill="url(#g)"/><path d="M78 54q34-34 74-6 34 24 30 70-4 48-46 66-40-10-62-46-16-44 4-84z" fill="#F4A261" stroke="#E07A3F" stroke-width="6"/><path d="M42 122q34-30 74-14 24 14 18 46-10 36-52 40-40 2-58-20-8-30 18-52z" fill="url(#g)"/><path d="M66 112 50 44l40 58zM112 104l10-66 16 72zM34 142 12 116l36 8z" fill="#FFF7E6" stroke="#CBB994" stroke-width="4" stroke-linejoin="round"/><circle cx="82" cy="142" r="9" fill="#1E293B"/><circle cx="85" cy="139" r="3" fill="#fff"/><path d="M30 172q18 10 36 4" fill="none" stroke="#1F6B4A" stroke-width="5" stroke-linecap="round"/></svg>',
}
_refs=refs
def refs(spec):
    if spec.startswith('prep:'): return ['f:cat-face','f:package','f:cat']
    if spec.startswith('svg:'): return []
    return _refs(spec)
_split=split_ops
def svg_png(name):
    import json,subprocess,os
    f=WORK+f'png/svg_{name}.png'
    if not os.path.exists(f):
        json.dump([[f'svg_{name}',SVG[name]]],open(WORK+'todo2.json','w')); subprocess.run(['node',str(HERE/'render.js'),WORK+'todo2.json',WORK+'png','300'],cwd=WORK,env=dict(os.environ,NODE_PATH=MODULES),check=True,capture_output=True)
    return Image.open(f).convert('RGBA')
_element=element
def element(tok):
    if tok.startswith('svg:'): return svg_png(tok[4:])
    return _element(tok)
_compose=compose
def compose(key,spec):
    if spec.startswith('prep:'):
        c=background(key); cat=Image.open(icons.png('f:cat-face')).convert('RGBA'); box=Image.open(icons.png('f:package')).convert('RGBA'); w=spec[5:]
        def p(im,s,x,y): paste(c,fit(im,s),x,y)
        if w=='on': p(box,170,160,216); p(cat,130,160,84)
        elif w=='in':
            p(cat,140,160,112); b=fit(box,190); paste(c,b.crop((0,int(b.height*.28),b.width,b.height)),160,218)
        elif w=='behind': p(cat,150,206,112); p(box,190,132,196)
        elif w=='between': p(box,112,64,190); p(box,112,256,190); p(cat,112,160,176)
        elif w=='next': p(box,150,100,186); p(cat,130,240,192)
        elif w=='near': p(box,120,84,196); p(cat,104,236,204)
        return c
    return _compose(key,spec)
