"""Actual bundled UltraFace + ArcFace desktop inference; no Android-runtime claim.
Samples: OpenCV upstream samples/data/lena.jpg and messi5.jpg, downloaded separately.
No public or private sample images or face vectors are included in source packages.
"""
from pathlib import Path
import argparse,json
import numpy as np
from PIL import Image,ImageEnhance
import onnxruntime as ort
def main():
    p=argparse.ArgumentParser();p.add_argument('--models',required=True);p.add_argument('--samples',required=True);args=p.parse_args();models=Path(args.models);samples=Path(args.samples)
    options=ort.SessionOptions();options.log_severity_level=4
    detector=ort.InferenceSession(str(models/'version-RFB-320.onnx'),sess_options=options,providers=['CPUExecutionProvider']);encoder=ort.InferenceSession(str(models/'arcface.onnx'),sess_options=options,providers=['CPUExecutionProvider'])
    def detect(im):
        a=np.asarray(im.resize((320,240),Image.Resampling.BILINEAR),dtype=np.float32);a=((a-127)/128).transpose(2,0,1)[None]
        scores,boxes=detector.run(['scores','boxes'],{'input':a});candidates=[(float(s[1]),np.clip(b,0,1)) for s,b in zip(scores[0],boxes[0]) if s[1]>=.85 and (b[2]-b[0])*im.width>=32 and (b[3]-b[1])*im.height>=32];candidates.sort(key=lambda x:-x[0]);kept=[]
        for score,b in candidates:
            def iou(k):
                inter=np.maximum(0,np.minimum(k[2:],b[2:])-np.maximum(k[:2],b[:2])).prod();union=(k[2:]-k[:2]).prod()+(b[2:]-b[:2]).prod()-inter;return inter/union if union>0 else 0
            if not any(iou(k)>.3 for k in kept):kept.append(b)
        return kept
    def embed(im,b):
        w,h=(b[2:]-b[:2])*[im.width,im.height];cx,cy=(b[:2]+b[2:])/2*[im.width,im.height];l=max(0,min(im.width-1,int(cx-.7*w)));t=max(0,min(im.height-1,int(cy-.7*h)));r=max(l+1,min(im.width,int(cx+.7*w)));bottom=max(t+1,min(im.height,int(cy+.7*h)));face=im.crop((l,t,r,bottom)).resize((112,112),Image.Resampling.BILINEAR);a=(np.asarray(face,dtype=np.float32)-127.5)/127.5;v=encoder.run(['embedding'],{'input_1':a[None]})[0][0];return v/np.linalg.norm(v)
    first=Image.open(samples/'lena.jpg').convert('RGB');second=Image.open(samples/'messi5.jpg').convert('RGB');f=detect(first);g=detect(second);assert len(f)==1 and len(g)>=1,(len(f),len(g));q=embed(first,f[0]);other=embed(second,g[0]);assert q.shape==(512,) and np.isfinite(q).all();repeat=embed(first,f[0]);bright=ImageEnhance.Brightness(first).enhance(1.08);b=detect(bright);assert len(b)==1;similarity=float(q@embed(bright,b[0]));different=float(q@other);blank=Image.new('RGB',(512,512),'white');assert not detect(blank)
    result={'detected_first':len(f),'detected_second':len(g),'same_image_cosine':float(q@repeat),'mild_brightness_cosine':similarity,'different_person_cosine':different,'threshold':.65,'blank_faces':0,'limitation':'Two public people, same-image brightness transform; not independent user identity accuracy or Android execution.'};assert result['same_image_cosine']>.99 and similarity>=.65 and different<.65,result
    root=Path(__file__).resolve().parents[1];(root/'build').mkdir(exist_ok=True);(root/'build/real-face-results.json').write_text(json.dumps(result,indent=2),encoding='utf-8');print(json.dumps(result))
if __name__=='__main__':main()
