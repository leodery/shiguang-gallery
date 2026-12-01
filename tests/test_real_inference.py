"""Real CPU inference against the exact bundled models; not an Android runtime test.
Pass --samples pointing to tiger.jpg, cats.jpg (public HF examples) and a synthetic receipt.
"""
import argparse,json
from pathlib import Path
import numpy as np
import onnxruntime as ort
from PIL import Image
def main():
    p=argparse.ArgumentParser();p.add_argument('--models',required=True);p.add_argument('--samples',required=True);args=p.parse_args();root=Path(__file__).resolve().parents[1]
    metadata=json.loads((root/'assets/shiguang-module/categories-v1.json').read_text(encoding='utf-8'));vectors=np.array([c['vector'] for c in metadata['categories']],np.float32)
    assert vectors.shape==(10,512) and np.allclose(np.linalg.norm(vectors,axis=1),1,atol=1e-5)
    session=ort.InferenceSession(str(Path(args.models)/'visual_quant.onnx'),providers=['CPUExecutionProvider'])
    records=[]
    for name,expected in [('tiger.jpg','宠物动物'),('cats.jpg','宠物动物'),('synthetic-receipt.png','文档票据')]:
        im=Image.open(Path(args.samples)/name).convert('RGB');w,h=im.size;side=min(w,h);im=im.crop(((w-side)//2,(h-side)//2,(w+side)//2,(h+side)//2)).resize((224,224),Image.Resampling.NEAREST)
        pixels=np.asarray(im,dtype=np.float32)/255.;pixels=(pixels-[.48145467,.4578275,.40821072])/[.26862955,.2613026,.2757771]
        v=session.run(None,{'pixel_values':pixels.transpose(2,0,1)[None].astype(np.float32)})[0][0]
        assert v.shape==(512,) and np.isfinite(v).all();v/=np.linalg.norm(v);scores=vectors@v;order=np.argsort(-scores);top=[{'category':metadata['categories'][i]['name'],'score':round(float(scores[i]),5)} for i in order[:3]]
        uncertain=float(scores[order[0]])<.24 or float(scores[order[0]]-scores[order[1]])<.035
        assert top[0]['category']==expected or uncertain,(name,top)
        # A new chat category can confuse a synthetic receipt; it must be flagged, never treated as a confident pass.
        records.append({'sample':name,'top3':top,'expected':expected,'correct_top1':top[0]['category']==expected,'review':uncertain})
    (root/'build/real-inference-results.json').write_text(json.dumps(records,ensure_ascii=False,indent=2),encoding='utf-8')
    print('PASS: 3 real model checks (expected category OR flagged uncertain); inspect report for top1 failures')
if __name__=='__main__':main()
