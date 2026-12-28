import numpy as np,scipy.signal as ss,sherpa_onnx
D='m/sherpa-onnx-nemo-parakeet-tdt-0.6b-v2-int8/'
Q=sherpa_onnx.OfflineRecognizer.from_transducer(encoder=D+'encoder.int8.onnx',decoder=D+'decoder.int8.onnx',joiner=D+'joiner.int8.onnx',tokens=D+'tokens.txt',num_threads=2,model_type='nemo_transducer')
def hear(x,sr=44100):
    y=ss.resample_poly(x,16000,sr) if sr!=24000 else ss.resample_poly(x,2,3);y=np.concatenate([np.zeros(4800),y,np.zeros(4800)]).astype(np.float32);y*=.3/max(1e-6,np.abs(y).max());s=Q.create_stream();s.accept_waveform(16000,y);Q.decode_stream(s);return s.result.text.strip()
