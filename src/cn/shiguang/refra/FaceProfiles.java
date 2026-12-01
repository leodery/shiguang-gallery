package cn.shiguang.refra;
import android.content.Context;
import android.util.AtomicFile;
import org.json.*;
import java.io.*;
import java.util.*;
/** No raw images, no upload, no Android system backup of identity templates. */
final class FaceProfiles {
    final AtomicFile file;
    FaceProfiles(Context c){file=new AtomicFile(new File(c.getNoBackupFilesDir(),"shiguang-face-profiles-v1.json"));}
    synchronized JSONArray rows(){try(InputStream in=file.openRead()){return new JSONArray(new String(OfflineClassifier.read(in),"UTF-8"));}catch(FileNotFoundException e){return new JSONArray();}catch(Exception e){throw new IllegalStateException("人脸登记记录无法读取，请先重置登记",e);}}
    synchronized List<FaceIdentityMatcher.Profile> load(){List<FaceIdentityMatcher.Profile> out=new ArrayList<>();JSONArray rows=rows();for(int n=0;n<rows.length();n++)try{JSONObject o=rows.getJSONObject(n);JSONArray a=o.getJSONArray("vector");if(a.length()!=512)throw new IllegalArgumentException();float[] v=new float[512];for(int i=0;i<512;i++)v[i]=(float)a.getDouble(i);out.add(new FaceIdentityMatcher.Profile(o.getString("label"),v));}catch(Exception e){throw new IllegalStateException("人脸登记记录损坏，请重置登记",e);}return out;}
    synchronized boolean add(String label,float[] vector){try{JSONArray rows=rows(),v=new JSONArray();for(float x:CorrectionMatcher.normalize(vector))v.put((double)x);rows.put(new JSONObject().put("label",label).put("vector",v).put("time",System.currentTimeMillis()));return write(rows);}catch(Exception e){return false;}}
    synchronized boolean write(JSONArray rows){FileOutputStream out=null;try{out=file.startWrite();out.write(rows.toString().getBytes("UTF-8"));file.finishWrite(out);return true;}catch(Exception e){if(out!=null)file.failWrite(out);return false;}}
    synchronized boolean clear(){return write(new JSONArray());}
}
