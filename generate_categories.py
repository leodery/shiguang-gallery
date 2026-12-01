"""Generate fixed category vectors using the exact text model already in the official APK.
Only English ASCII prompts are used; Chinese names are UI labels, not CLIP text queries.
Run with numpy, Pillow and onnxruntime installed. Model files are extracted locally, never uploaded.
"""
import argparse,hashlib,json,re,zipfile
from pathlib import Path
import numpy as np
import onnxruntime as ort

CATEGORIES={
 '人物':['a photo of a person','a portrait of a person','a selfie with animal ears and nose face filters','a screenshot of a video showing a human face'],
 '风景照':['a landscape photograph of mountains and a lake','a photo of the sea and a beach','a photo of a sunset in nature','a photo of a road and city buildings','a photo of a city street and architecture'],
 '美食':['a photo of food on a plate','a photo of a cooked meal','a photo of a cake and dessert','a photo of drinks on a table'],
 '宠物动物':['a photo of a pet dog','a photo of a pet cat','a photo of a wild animal','a photo of a bird'],
 '文档票据':['a photo of a printed document','a photo of a receipt','a photo of a book page with text','a photo of a handwritten note'],
 '交通工具':['a close up photo of a car','a close up photo of a train','a close up photo of an airplane','a close up photo of a bicycle'],
 '聊天记录':['a mobile messaging app interface with green and white chat bubbles','a phone screen showing a conversation in chat bubbles','a screenshot of wechat chat bubbles and user avatars','a screenshot of a messaging app with user avatars'],
 '花草植物':['a photo of flowers','a photo of a plant','a close up photo of leaves','a photo of a garden'],
 '电子产品':['a photo of a laptop computer','a photo of a mobile phone','a photo of a camera','a photo of electronic devices'],
 '服饰物品':['a photo of clothing','a photo of shoes','a photo of a handbag','a photo of a household object'],
}
def tokenizer(vocab,merges):
    ranks={tuple(line.split()):i for i,line in enumerate(merges.splitlines()[1:]) if len(line.split())==2}
    cache={}
    def word(token):
        if token in cache:return cache[token]
        pieces=list(token[:-1])+[token[-1]+'</w>']
        while len(pieces)>1:
            pair=min(zip(pieces,pieces[1:]),key=lambda x:ranks.get(x,10**9))
            if pair not in ranks:break
            out=[];i=0
            while i<len(pieces):
                if i+1<len(pieces) and (pieces[i],pieces[i+1])==pair:out.append(pieces[i]+pieces[i+1]);i+=2
                else:out.append(pieces[i]);i+=1
            pieces=out
        cache[token]=[vocab[p] for p in pieces];return cache[token]
    def encode(text):
        assert re.fullmatch('[a-z ]+',text)
        values=[49406]
        for token in text.split():values+=word(token)
        values=values[:76]+[49407];mask=[1]*len(values)
        return values+[0]*(77-len(values)),mask+[0]*(77-len(values))
    return encode
def main():
    p=argparse.ArgumentParser();p.add_argument('--base',required=True);args=p.parse_args();root=Path(__file__).resolve().parent
    temp=root/'build/model-generation';temp.mkdir(parents=True,exist_ok=True)
    with zipfile.ZipFile(args.base) as z:
        model=z.read('assets/textual_quant.onnx');path=temp/'textual_quant.onnx';path.write_bytes(model)
        encode=tokenizer(json.loads(z.read('assets/vocab.json')),z.read('assets/merges.txt').decode())
        vision_sha=hashlib.sha256(z.read('assets/visual_quant.onnx')).hexdigest()
    session=ort.InferenceSession(str(path),providers=['CPUExecutionProvider'])
    rows=[]
    for name,prompts in CATEGORIES.items():
        tokens=[encode(s) for s in prompts];values=session.run(None,{'input_ids':np.array([t[0] for t in tokens],np.int32),'attention_mask':np.array([t[1] for t in tokens],np.int32)})[0]
        values/=np.linalg.norm(values,axis=1,keepdims=True);vector=values.mean(axis=0);vector/=np.linalg.norm(vector)
        rows.append({'name':name,'prompts':prompts,'vector':[round(float(v),8) for v in vector]})
    output=root/'assets/shiguang-module/categories-v1.json';output.parent.mkdir(parents=True,exist_ok=True)
    output.write_text(json.dumps({'version':1,'vision_sha256':vision_sha,'text_sha256':hashlib.sha256(model).hexdigest(),'categories':rows},ensure_ascii=False,separators=(',',':')),encoding='utf-8')
    print('Generated',len(rows),'real model category embeddings; vision SHA256',vision_sha)
if __name__=='__main__':main()
