package cn.shiguang.refra;
import android.content.*;
import org.json.*;
import java.io.*;
import java.util.*;
/** Device-private correction records and disposable encoder cache. */
final class CorrectionMemory {
    final SharedPreferences records;final File cache;
    CorrectionMemory(Context c){records=c.getSharedPreferences("shiguang-corrections-v1",0);cache=new File(c.getCacheDir(),"shiguang-embeddings-v1");cache.mkdirs();}
    File file(String id){return new File(cache,java.util.UUID.nameUUIDFromBytes(id.getBytes(java.nio.charset.StandardCharsets.UTF_8))+".bin");}
    synchronized void cache(String id,float[] vector)throws IOException{File f=file(id),tmp=new File(f+".tmp");try(DataOutputStream out=new DataOutputStream(new FileOutputStream(tmp))){for(float v:CorrectionMatcher.normalize(vector))out.writeFloat(v);}if(!tmp.renameTo(f))throw new IOException("特征缓存保存失败");}
    synchronized float[] cached(String id){try(DataInputStream in=new DataInputStream(new FileInputStream(file(id)))){float[] v=new float[512];for(int i=0;i<512;i++)v[i]=in.readFloat();return CorrectionMatcher.normalize(v);}catch(Exception e){return null;}}
    synchronized boolean remember(String id,String name,String old,String label,float[] vector){try{JSONArray values=new JSONArray();for(float v:CorrectionMatcher.normalize(vector))values.put((double)v);JSONObject o=new JSONObject().put("id",id).put("name",name).put("before",old).put("label",label).put("time",System.currentTimeMillis()).put("vector",values);return records.edit().putString(id,o.toString()).commit();}catch(Exception e){return false;}}
    synchronized List<CorrectionMatcher.Sample> samples(){List<CorrectionMatcher.Sample> out=new ArrayList<>();for(Map.Entry<String,?> e:records.getAll().entrySet())try{JSONObject o=new JSONObject((String)e.getValue());JSONArray a=o.getJSONArray("vector");if(a.length()!=512)continue;float[] v=new float[512];for(int i=0;i<512;i++)v[i]=(float)a.getDouble(i);out.add(new CorrectionMatcher.Sample(e.getKey(),o.getString("label"),v));}catch(Exception ignored){}return out;}
    synchronized List<JSONObject> history(){List<JSONObject> out=new ArrayList<>();for(Object v:records.getAll().values())try{out.add(new JSONObject((String)v));}catch(Exception ignored){}Collections.sort(out,(x,y)->Long.compare(y.optLong("time"),x.optLong("time")));return out;}
    synchronized boolean remove(String id){return records.edit().remove(id).commit();}
    synchronized boolean migrate(String old,String next){if(old.equals(next)||!records.contains(old))return true;return records.edit().putString(next,rewritten(old,next)).remove(old).commit();}
    String rewritten(String old,String next){try{return new JSONObject(records.getString(old,"{}")).put("id",next).toString();}catch(Exception e){return records.getString(old,"");}}
}

