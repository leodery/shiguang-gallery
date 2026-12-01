package cn.shiguang.refra;

import android.content.Context;
import android.graphics.*;
import org.json.*;
import java.io.*;
import java.lang.reflect.*;
import java.nio.FloatBuffer;
import java.security.MessageDigest;
import java.util.*;

/** Executes the actual bundled CLIP image encoder using ReFra's bundled ONNX runtime. */
final class OfflineClassifier implements AutoCloseable {
    final Context context;final String[] names;final float[][] vectors;final Object environment,session;final Method tensorFactory,run;
    OfflineClassifier(Context context)throws Exception{this.context=context;JSONObject metadata;try(InputStream in=context.getAssets().open("shiguang-module/categories-v1.json")){metadata=new JSONObject(new String(read(in),"UTF-8"));}JSONArray rows=metadata.getJSONArray("categories");names=new String[rows.length()];vectors=new float[rows.length()][512];for(int c=0;c<rows.length();c++){JSONObject row=rows.getJSONObject(c);names[c]=row.getString("name");JSONArray v=row.getJSONArray("vector");if(v.length()!=512)throw new IOException("分类向量尺寸不正确");for(int i=0;i<512;i++)vectors[c][i]=(float)v.getDouble(i);}
        File dir=new File(context.getFilesDir(),"shiguang-local-model");if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("无法创建模型目录");File model=new File(dir,"visual_quant.onnx");String expected=metadata.getString("vision_sha256");if(!model.isFile()||!digest(model).equals(expected)){File temp=new File(dir,"visual.tmp");try(InputStream in=context.getAssets().open("visual_quant.onnx");FileOutputStream out=new FileOutputStream(temp)){byte[] buffer=new byte[65536];int n;while((n=in.read(buffer))!=-1)out.write(buffer,0,n);out.getFD().sync();}if(!digest(temp).equals(expected))throw new IOException("模型校验失败");if(!temp.renameTo(model))throw new IOException("模型缓存无法保存");}
        Class<?> envClass=Class.forName("ai.onnxruntime.OrtEnvironment"),optionsClass=Class.forName("ai.onnxruntime.OrtSession$SessionOptions"),tensorClass=Class.forName("ai.onnxruntime.OnnxTensor"),sessionClass=Class.forName("ai.onnxruntime.OrtSession");environment=envClass.getMethod("getEnvironment").invoke(null);Object options=optionsClass.getConstructor().newInstance();try{optionsClass.getMethod("setIntraOpNumThreads",int.class).invoke(options,2);session=envClass.getMethod("createSession",String.class,optionsClass).invoke(environment,model.getAbsolutePath(),options);}finally{closeObject(options);}tensorFactory=tensorClass.getMethod("createTensor",envClass,FloatBuffer.class,long[].class);run=sessionClass.getMethod("run",Map.class);
    }
    CategoryMatcher.Match classify(Bitmap source)throws Exception{return CategoryMatcher.match(embedding(source),vectors);}
    float[] embedding(Bitmap source)throws Exception{int side=Math.min(source.getWidth(),source.getHeight());Bitmap crop=Bitmap.createBitmap(source,(source.getWidth()-side)/2,(source.getHeight()-side)/2,side,side);Bitmap small=Bitmap.createScaledBitmap(crop,224,224,false);try{int[] pixels=new int[224*224];small.getPixels(pixels,0,224,0,0,224,224);FloatBuffer input=FloatBuffer.allocate(3*pixels.length);float[] means={.48145467f,.4578275f,.40821072f},stds={.26862955f,.2613026f,.2757771f};for(int i=0;i<pixels.length;i++){int px=pixels[i];input.put(i,(Color.red(px)/255f-means[0])/stds[0]);input.put(pixels.length+i,(Color.green(px)/255f-means[1])/stds[1]);input.put(2*pixels.length+i,(Color.blue(px)/255f-means[2])/stds[2]);}input.rewind();Object tensor=null,result=null;try{tensor=tensorFactory.invoke(null,environment,input,new long[]{1,3,224,224});result=run.invoke(session,Collections.singletonMap("pixel_values",tensor));Object value=result.getClass().getMethod("get",int.class).invoke(result,0);Object raw=value.getClass().getMethod("getValue").invoke(value);return ((float[][])raw)[0].clone();}finally{closeObject(result);closeObject(tensor);}}finally{if(small!=crop&&small!=source)small.recycle();if(crop!=source)crop.recycle();}}
    static byte[] read(InputStream in)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1)out.write(b,0,n);return out.toByteArray();}
    static String digest(File file)throws Exception{MessageDigest md=MessageDigest.getInstance("SHA-256");try(InputStream in=new FileInputStream(file)){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)md.update(b,0,n);}StringBuilder out=new StringBuilder();for(byte b:md.digest())out.append(String.format(Locale.ROOT,"%02x",b&255));return out.toString();}
    static void closeObject(Object value){if(value instanceof AutoCloseable)try{((AutoCloseable)value).close();}catch(Exception ignored){}}
    public void close(){closeObject(session);}
}
