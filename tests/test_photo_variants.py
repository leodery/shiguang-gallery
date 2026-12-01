"""Desktop approximation of Android thumbnail features on real public sample photos."""
from pathlib import Path
from PIL import Image,ImageEnhance
import numpy as np
import argparse,io,json,hashlib
def descriptors(im):
    im=im.convert('RGB');w,h=im.size;s=min(1,128/max(w,h));im=im.resize((max(1,round(w*s)),max(1,round(h*s))),Image.Resampling.BILINEAR)
    def one(im):
        a=np.asarray(im.resize((9,8),Image.Resampling.BILINEAR),dtype=np.int32);gray=(a[:,:,0]*77+a[:,:,1]*150+a[:,:,2]*29)>>8
        bits=(gray[:,:8]>gray[:,1:]).ravel();v=0
        for b in bits:v=(v<<1)|int(b)
        a=np.asarray(im.resize((8,8),Image.Resampling.BILINEAR),dtype=np.int32);g=(a[:,:,0]*77+a[:,:,1]*150+a[:,:,2]*29)>>8
        return v,im.width/im.height,a.mean(axis=(0,1)),g
    w,h=im.size;x=round(w*.05);y=round(h*.05)
    return [one(im),one(im.crop((x,y,w-x,h-y)))]
def matches(a,b):
    for h,r,c,g in descriptors(a):
        for h2,r2,c2,g2 in descriptors(b):
            if (h^h2).bit_count()<=6 and abs(r-r2)/max(r,r2)<=.05 and abs(c-c2).sum()<=72 and ((g-g2)**2).sum()<=64*28*28:return True
    return False
def main():
    parser=argparse.ArgumentParser();parser.add_argument('--samples',required=True);args=parser.parse_args();root=Path(__file__).resolve().parents[1]
    cat=Image.open(Path(args.samples)/'cats.jpg').convert('RGB');tiger=Image.open(Path(args.samples)/'tiger.jpg').convert('RGB');receipt=Image.open(Path(args.samples)/'synthetic-receipt.png').convert('RGB')
    b=io.BytesIO();cat.save(b,format='JPEG',quality=65);recompressed=Image.open(io.BytesIO(b.getvalue())).convert('RGB');w,h=cat.size;crop=cat.crop((round(w*.05),round(h*.05),w-round(w*.05),h-round(h*.05)))
    cases=[('recompressed',cat,recompressed,True),('mild brightness',cat,ImageEnhance.Brightness(cat).enhance(1.08),True),('ten percent crop',cat,crop,True),('different animal',cat,tiger,False),('unrelated receipt',cat,receipt,False)]
    out=[]
    for name,a,b,expected in cases:
        actual=matches(a,b);assert actual==expected,(name,actual);out.append({'case':name,'matched':actual,'expected':expected})
    (root/'build/photo-variant-results.json').write_text(json.dumps({'cases':out,'limitation':'Pillow approximation, not Android ImageDecoder/Bitmap runtime'},indent=2),encoding='utf-8');print('PASS: 5 real sample photo variant checks (desktop approximation)')
if __name__=='__main__':main()
