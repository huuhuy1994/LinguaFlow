import numpy as np,scipy.signal as ss,sherpa_onnx,pyworld as pw,re
D='m/sherpa-onnx-whisper-small.en/small.en-'
W=sherpa_onnx.OfflineRecognizer.from_whisper(encoder=D+'encoder.int8.onnx',decoder=D+'decoder.int8.onnx',tokens=D+'tokens.txt',num_threads=2)
def asr(a,sr=24000):
    y=ss.resample_poly(a,2,3) if sr==24000 else ss.resample_poly(a,16000,sr)
    y=np.concatenate([np.zeros(4000),y]).astype(np.float32);st=W.create_stream();st.accept_waveform(16000,y);W.decode_stream(st);return st.result.text.strip()
def wer(h,r):
    n=lambda s:re.sub(r"[^a-z' ]",' ',s.lower().replace('-',' ')).split()
    h,r=n(h),n(r);d=np.arange(len(h)+1)
    for i,a in enumerate(r,1):
        p=d.copy();d[0]=i
        for j,b in enumerate(h,1): d[j]=min(p[j]+1,d[j-1]+1,p[j-1]+(a!=b))
    return d[-1]/max(1,len(r))
def pitch(x,sr=24000): 
    x=x.astype(np.float64);f,t=pw.harvest(x,sr,f0_floor=90,f0_ceil=900,frame_period=5);return pw.stonemask(x,f,t,sr)
