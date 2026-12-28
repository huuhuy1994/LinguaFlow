import mido,subprocess,os,numpy as np,soundfile as sf,random
CH=dict(C=(0,(0,4,7)),F=(5,(0,4,7)),G=(7,(0,4,7)),G7=(7,(0,4,7,10)),D7=(2,(0,4,7,10)),D=(2,(0,4,7)))
SF2='/usr/share/sounds/sf2/FluidR3_GM.sf2'
INTRO=2  # bars
def voicing(ch,key,lo=52):
    r,iv=CH[ch];n=sorted({lo+((r+key+i-lo)%12) for i in iv});return n
def bassnote(ch,key,fifth=False):
    r=CH[ch][0]+key+(7 if fifth else 0);return 33+((r-33)%12)
class Seq:
    def __init__(s): s.ev=[]
    def n(s,ch,t,d,p,v): s.ev.append((t,1,ch,int(p),int(max(1,min(127,v)))));s.ev.append((t+d,0,ch,int(p),0))
    def save(s,path,unit,prog,vol,pan,tail):
        m=mido.MidiFile(ticks_per_beat=480);tr=mido.MidiTrack();m.tracks.append(tr)
        tr.append(mido.MetaMessage('set_tempo',tempo=int(round(unit*1e6)),time=0))
        for c,p in prog.items():
            tr.append(mido.Message('program_change',channel=c,program=p,time=0))
            tr.append(mido.Message('control_change',channel=c,control=7,value=vol.get(c,100),time=0))
            tr.append(mido.Message('control_change',channel=c,control=10,value=pan.get(c,64),time=0))
            tr.append(mido.Message('control_change',channel=c,control=91,value=45,time=0))
        tr.append(mido.Message('control_change',channel=9,control=7,value=vol.get(9,100),time=0))
        last=0
        for t,on,c,p,v in sorted(s.ev,key=lambda e:(round(e[0]*480),e[1])):
            k=int(round(t*480));tr.append(mido.Message('note_on' if on else 'note_off',channel=c,note=p,velocity=v,time=k-last));last=k
        tr.append(mido.Message('control_change',channel=0,control=7,value=vol.get(0,100),time=int(tail*480)))
        m.save(path)
def timeline(s):
    """bars -> chords; notes with absolute position in units, from the first full bar after the intro"""
    m=s['meter'];bar=0;chords=[];mel=[];lines=[]
    for l in s['L']:
        pos=bar*m-float(l['pick']);st=pos;W={}
        for w,x,g in l['seq']:
            ln=float(sum(n for _,n in g))
            if w is not None:
                a,b=W.get(w,(pos,pos));W[w]=(min(a,pos),pos+ln)
                q=pos
                for mm,n in g: mel.append((q,float(n),mm+s['key'],x.strip()=='*'));q+=float(n)
            pos+=ln
        lines.append(dict(start=st,end=pos,words=[W[i] for i in range(len(l['words']))],bar=bar))
        for c in l['chords']:
            for i,x in enumerate(c): chords.append((bar*m+i*m/len(c),m/len(c),x))
            bar+=1
    return bar,chords,mel,lines
def arrange(s,out):
    m=s['meter'];f=s['feel'];bars,chords,mel,lines=timeline(s);O=INTRO*m
    rnd=random.Random(s['id']);h=lambda v:v+rnd.randint(-5,5)
    A=Seq();G=Seq();K=Seq()
    tonic=chords[-1][2]
    full=[(i*m+O*0,m,tonic) for i in range(INTRO)]+[(t+O,d,c) for t,d,c in chords]
    end=O+bars*m
    six=m==6
    # harmony, one bar segment at a time
    for t,d,c in full:
        v=voicing(c,s['key']);b=bassnote(c,s['key']);b5=bassnote(c,s['key'],True)
        if six:
            for k in range(0,int(d),3):
                A.n(1,t+k,2.4,b if k%6==0 else b5,h(92))
                for j in(1,2):
                    for p in v: A.n(0,t+k+j,.8,p,h(62 if j==1 else 54))
                for p in v: A.n(3,t+k,2.8,p,h(38))
        elif f=='lullaby':
            A.n(1,t,d*.95,b,h(78))
            arp=[v[0],v[1],v[2],v[0]+12]
            for k in range(int(d*2)): A.n(0,t+k*.5,1.4,arp[[0,2,1,2][k%4]]+12*(k%4==3),h(66))
            for p in v: A.n(3,t,d*.98,p,h(48))
        else:
            for k in range(int(d)):
                beat=int(t+k)%4
                if beat in(0,2): A.n(1,t+k,.85,b if beat==0 or d<4 and k==0 else b5,h(98))
                if beat in(1,3) or f in('bounce','sleigh'):
                    for p in v: A.n(0,t+k+(0 if beat in(1,3) else .5),.42,p,h(74 if beat in(1,3) else 52))
                if beat in(1,3) and f in('country','march','bounce'):
                    for p in v: A.n(0,t+k+.5,.3,p,h(50))
            if f in('bounce','sleigh','march'):
                for p in v: A.n(3,t,d*.9,p,h(46))
            if f=='country':
                arp=[v[0]+12,v[2],v[1]+12,v[2]]
                for k in range(int(d*2)): A.n(3,t+k*.5,.4,arp[k%4],h(50))
    # rhythm
    for b in range(INTRO+bars):
        t=b*m;last=b==INTRO+bars-1
        if six:
            A.n(9,t,.2,36,h(72));A.n(9,t+3,.2,37,h(58))
            for k in range(6): A.n(9,t+k,.1,70,h(58 if k%3==0 else 40))
        elif f=='lullaby':
            if b%2==0: A.n(9,t,.5,81,46)
        else:
            for k in(0,2): A.n(9,t+k,.2,36,h(84))
            for k in(1,3): A.n(9,t+k,.2,{'march':38,'country':37,'bounce':37,'sleigh':37}[f],h(66 if f!='march' else 58))
            for k in range(8): A.n(9,t+k*.5,.1,70 if f!='sleigh' else 54,h((56 if k%2==0 else 40)+(8 if f=='sleigh' else 0)))
    # count-in: wood block on the last intro bar, so a child knows when to start
    for k in range(0,m,3 if six else 1): A.n(9,(INTRO-1)*m+k,.2,76 if k==0 else 77,96)
    # ending
    c=voicing(tonic,s['key'])
    for i,p in enumerate([c[0]+12,c[1]+12,c[2]+12,c[0]+24]): G.n(2,end+i*(.25 if not six else .5),3,p,84)
    for p in c: A.n(0,end,3,p,72)
    A.n(1,end,3,bassnote(tonic,s['key']),88);A.n(9,end,1,36,80);A.n(9,end,2,81,60)
    # intro tune: the opening notes of the song played once by the bell
    for t,n,p,clap in mel:
        if t<(INTRO-1)*m-.01 and t>=0 and not clap: G.n(2,t,n*.95,p+12,82)
    for t,n,p,clap in mel:
        if clap:
            K.n(9,O+t,.2,39,112)
        else: G.n(2,O+t,n*.95,p+12,h(80))
    prog={'lullaby':{0:46,1:32,2:10,3:49},'bounce':{0:24,1:32,2:9,3:0},'march':{0:0,1:58,2:9,3:0},'country':{0:25,1:32,2:9,3:105},'waltz':{0:24,1:32,2:9,3:21},'sleigh':{0:0,1:32,2:9,3:48}}[f]
    vol={0:96,1:104,2:92,3:{'lullaby':58,'country':64,'waltz':50}.get(f,70),9:88}
    pan={0:50,1:64,2:78,3:80}
    unit=s['unit'];paths=[]
    for nm,q in(('comp',A),('guide',G))+((('clap',K),) if K.ev else ()):
        mid=f'{out}/{s["id"]}_{nm}.mid';wav=f'{out}/{s["id"]}_{nm}.wav';q.save(mid,unit,prog,vol,pan,4)
        subprocess.run(['fluidsynth','-ni','-q','-g','0.6','-r','44100','-o','synth.reverb.room-size=0.35','-o','synth.reverb.level=0.35','-o','synth.chorus.active=0','-T','wav','-F',wav,SF2,mid],check=True,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
        paths.append(wav)
    return paths,dict(intro=O*unit,lines=lines,bars=bars,end=end*unit,mel=mel)
if __name__=='__main__':
    import songs,sys;os.makedirs('stems',exist_ok=True)
    for s in songs.build():
        p,i=arrange(s,'stems');x,sr=sf.read(p[0]);g,_=sf.read(p[1]);print(s['id'],round(len(x)/sr,1),'s peak',round(np.abs(x).max(),2),round(np.abs(g).max(),2),'intro',round(i['intro'],2),'end',round(i['end'],1))
