"""Đổi bản nhạc trong songs.py thành bản nhạc cho chương trình hát OpenUtau.Cli."""
import json,sys,os,random
import songs,arrange
SING=os.environ.get('CHIAKI','chiaki')+'/Singers/Chiaki'
LET={k:v for k,v in (x.split(':') for x in "A:ey;B:b iy;C:s iy;D:d iy;E:iy;F:eh f;G:jh iy;H:ey ch;I:ay;J:jh ey;K:k ey;L:eh l;M:eh m;N:eh n;O:ow;P:p iy;Q:k y uw;R:aa r;S:eh s;T:t iy;U:y uw;V:v iy;W:d ah b ah l y uw;X:eh k s;Y:w ay;Z:z iy;Cs:s iy z".split(';'))}
HUMAN=dict(time=.009,breath=1);VG=0.;LG=.045
FIX={k:v for k,v in (x.split(':') for x in "a:ah;an:ah n;baa:b aa aa;sheep:sh iy iy p;rain:r eh eh y n;spain:s p eh eh y n;oink:oy ng k;o'er:ao r;this:dh ih s;our:aw r;and:ae n d;ears:iy r z;with:w ih dh;here:hh iy r;merrily:m eh r ih l iy;full:f uh l l".split(';'))}
def lyric(t,sid,prev):
    p=None
    if t in LET and (sid in('abc','bingo') or t in 'EO' or (t=='I' and prev=='E')): p=LET[t]
    elif t.lower()=='o': p='ow'
    elif t.lower() in FIX: p=FIX[t.lower()]
    return t if p is None else f"{t}[{' '.join('en/'+x if x!='hh' else 'hh' for x in p.split())}]"
B={s['id']:s for s in songs.build()}
def human(N,s,U,sid):
    """nobody lands every note on the grid, and nobody sings a whole song on one breath"""
    r=random.Random(sid);sec=lambda t:int(round(t/s['unit']*U));out=[]
    starts={i for i,n in enumerate(N) if i==0 or n['position']-(N[i-1]['position']+N[i-1]['duration'])>sec(.16)}
    if HUMAN['time']:
        P=[n['position'] for n in N]
        for i,n in enumerate(N):
            if n['lyric'].startswith('+') or i in starts: continue
            d=sec(max(-.018,min(.018,r.gauss(.002,HUMAN['time']))));d=max(d,-N[i-1]['duration']//5)
            if N[i-1]['position']+N[i-1]['duration']>=P[i]-2: N[i-1]['duration']+=d   # still joined to the note before
            n['position']+=d;n['duration']-=d
    if HUMAN['breath']:
        for i in sorted(starts,reverse=True):
            a=N[i-1]['position']+N[i-1]['duration'] if i else N[i]['position']-sec(1);b=N[i]['position']-sec(.10);L=min(b-a-sec(.03),sec(r.uniform(.24,.34)))
            if L>=sec(.14): N.insert(i,dict(lyric='AP[AP]',tone=N[i]['tone'],position=int(b-L),duration=int(L)))
def score(sid,tr=0,fix={},curves={},breath=.3,young=0):
    """absolute ticks: song starts after the two-bar intro, 480 ticks = one quarter (or three eighths in 6/8 scaled by unit)"""
    s=B[sid];six=s['meter']==6;U=240 if six else 480;bpm=60/(s['unit']*(2 if six else 1))
    bpm/=2**(young/12);tr-=young;N=[];m=s['meter'];bar=0
    for l in s['L']:
        pos=arrange.INTRO*m+bar*m-float(l['pick']);prev=None;last=None
        for w,x,g in l['seq']:
            for j,(mm,n) in enumerate(g):
                n=float(n)
                if w is not None and x.strip()!='*':
                    a,b=l['words'][w];t=l['en'][a:b]
                    lyr=('+~' if j else '+') if (w==prev) else lyric(t,sid,last)
                    N.append(dict(lyric=lyr,tone=mm+s['key']+tr,position=int(round(pos*U)),duration=int(round(n*U))))
                    prev=w;last=t
                pos+=n
        # a singer breathes between lines: end the last note a little early
        if breath and N:
            g=min(breath+(.1 if HUMAN['breath'] and N[-1]['duration']/U*s['unit']>1.1 else 0), .4*N[-1]['duration']/U*s['unit'])/s['unit']*U
            rest=l['seq'][-1][0] is None
            if not rest: N[-1]['duration']-=int(g)
        bar+=len(l['bars'])
    # articulation: spelled letters stand apart, and a word that opens with a vowel is not swallowed by the one before it
    V=('aa','ae','ah','ao','aw','ay','eh','er','ey','ih','iy','ow','oy','uh','uw');lets=set(LET)-{'Cs'}
    def head(q): return q['lyric'].split('[en/')[1].split()[0].rstrip(']') if '[en/' in q['lyric'] else None
    def letter(q): return '[' in q['lyric'] and q['lyric'].split('[')[0] in lets
    for p,q in zip(N,N[1:]):
        if q['lyric'].startswith('+') or q['position']-(p['position']+p['duration'])>2: continue
        sec=p['duration']/U*s['unit'];voc=head(q) in V if head(q) else q['lyric'][0].lower() in 'aeio' and q['lyric'].lower() not in('one','once')
        cut=0
        if letter(p) and (letter(q) or voc): cut=LG
        elif letter(p) or letter(q): cut=LG*.5
        elif voc: cut=VG
        elif p['lyric'].lower().split('[')[0]=='baa': cut=.07
        p['duration']-=int(min(cut,.22*sec)/s['unit']*U)
    human(N,s,U,sid)
    return dict(name=sid,bpm=round(bpm,4),time_signature=[m,8 if six else 4],start=N[0]['position'],singer=SING,phonemizer="OpenUtau.Core.DiffSinger.DiffSingerEnglishPhonemizer",notes=N,curves=curves)
if __name__=='__main__':
    json.dump(score(sys.argv[1],int(sys.argv[2]) if len(sys.argv)>2 else 0,young=int(sys.argv[3]) if len(sys.argv)>3 else 0),open(f'work/{sys.argv[1]}.json','w'))
