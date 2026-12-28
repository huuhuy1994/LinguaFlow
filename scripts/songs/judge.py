"""Chấm độ rõ lời và đúng nốt của từng câu."""
import numpy as np,soundfile as sf,difflib,re,songs,arrange,scipy.signal as ss
from ears import *
from ears2 import hear
norm=lambda s:re.sub(r"[^a-z' ]",' ',s.lower().replace('-',' ').replace('abc',' a b c ').replace('mc','mac')).split()
SAME={'too':'to','two':'to','four':'for','hear':'here','o':'oh','see':'c','sea':'c','be':'b','bee':'b','eye':'i','aye':'i','cs':'c','why':'y','you':'u','are':'r','tea':'t','pea':'p','queue':'q','their':'there','ride':'ride','write':'ride','knick':'nick','knack':'nack','all':'all','merry':'mary','bah':'baa','ba':'baa','roll':'row','wool':'wool'}
can=lambda ws:[SAME.get(w,w) for w in ws if w not in('ah','uh','like')]
def lines(k,s,x,sr):
    _,_,mel,L=arrange.timeline(s);u=s['unit'];O=arrange.INTRO*s['meter'];ref=[can(norm(songs.sung(l,s))) for l in s['L']];got=np.zeros((len(L),2));best=np.zeros(len(L))
    for start in(0,1):
        i=0;first=True
        while i<len(L):
            j=i
            lim=9 if (start and first) else 22
            while j+1<len(L) and (L[j+1]['end']-L[i]['start'])*u<lim: j+=1
            first=False
            a=(O+L[i]['start'])*u-.4;b=(O+L[j]['end'])*u+.35;h=can(norm(hear(x[int(max(0,a)*sr):int(b*sr)],sr)));flat=[w for q in range(i,j+1) for w in ref[q]];own=[q for q in range(i,j+1) for _ in ref[q]];hit=np.zeros(len(flat))
            for m in difflib.SequenceMatcher(None,flat,h,autojunk=False).get_matching_blocks(): hit[m.a:m.a+m.size]=1
            for q in range(i,j+1):
                idx=[z for z,o in enumerate(own) if o==q];v=hit[idx].mean() if idx else 1;best[q]=max(best[q],v)
            i=j+1
    for q,l in enumerate(L):   # a line heard on its own counts too; spelled letters are judged by the second recogniser as well
        if best[q]>=.99: continue
        seg=x[int(max(0,(O+l['start'])*u-.4)*sr):int(((O+l['end'])*u+.3)*sr)]
        for rec in((hear,asr) if k in('abc','bingo') else (hear,)):
            h=can(norm(rec(seg,sr)));h=[c for w in h for c in (list(w) if k in('abc','bingo') and len(w)>1 and w not in ref[q] else [w])]
            m=sum(b.size for b in difflib.SequenceMatcher(None,ref[q],h,autojunk=False).get_matching_blocks());best[q]=max(best[q],m/max(1,len(ref[q])))
    return best
VOW={'aa','ae','ah','ao','aw','ay','eh','er','ey','ih','iy','ow','oy','uh','uw'}
def offnotes(s,dry,info,speed=2**.25,detail=False):
    """a note is judged on its vowel: the dip inside z, b or th belongs to speech, not to the tune"""
    _,_,mel,L=arrange.timeline(s);u=s['unit'];O=arrange.INTRO*s['meter'];f=pitch(ss.resample_poly(dry,80,147));r=np.zeros(len(L),int);D=[]
    ph=[(p['ms']/1000/speed,(p['ms']+p['duration_ms'])/1000/speed) for p in info['parts'][0]['phonemes'] if p['phoneme'].split('/')[-1] in VOW]
    for i,l in enumerate(L):
        for tt,ln,p,c in mel:
            if c or tt<l['start']-.01 or tt>=l['end']-.01: continue
            t0=(O+tt)*u;t1=t0+ln*u;v=max([(min(b,t1)-max(a,t0),max(a,t0),min(b,t1)) for a,b in ph if b>t0 and a<t1] or [(t1-t0,t0,t1)]);a,b=v[1:];q=f[int((a+(b-a)*.2)/.005):int((a+(b-a)*.9)/.005)+1];q=q[q>0]
            cents=1200*np.log2(np.median(q)/(440*2**((p-69)/12))) if len(q)>1 else None
            if cents is None or abs(cents)>70: r[i]+=1;D.append((i,round(tt,2),p,None if cents is None else round(cents)))
    return (r,D) if detail else r
