package cn.shiguang.refra;
import java.util.*;
/** Conservative nearest corrected examples. No updates to encoder weights. */
public final class CorrectionMatcher {
    public static final class Sample {
        public final String id,label; public final float[] vector;
        public Sample(String id,String label,float[] v){this.id=id;this.label=label;this.vector=normalize(v);}
    }
    public static final class Result {
        public final String label; public final float similarity; public final boolean conflict;
        Result(String l,float s,boolean c){label=l;similarity=s;conflict=c;}
    }
    static float[] normalize(float[] v){if(v.length!=512)throw new IllegalArgumentException("shape");double n=0;for(float x:v){if(!Float.isFinite(x))throw new IllegalArgumentException("finite");n+=x*x;}if(n<1e-12)throw new IllegalArgumentException("zero");float[] out=v.clone();for(int i=0;i<out.length;i++)out[i]/=Math.sqrt(n);return out;}
    public static Result match(float[] query,List<Sample> samples,String exclude){float[] q=normalize(query);Map<String,Float> scores=new HashMap<>();for(Sample s:samples){if(s.id.equals(exclude))continue;float dot=0;for(int i=0;i<512;i++)dot+=q[i]*s.vector[i];scores.put(s.label,Math.max(scores.getOrDefault(s.label,-1f),dot));}String label="";float top=-1,next=-1;for(Map.Entry<String,Float> e:scores.entrySet()){if(e.getValue()>top){next=top;top=e.getValue();label=e.getKey();}else next=Math.max(next,e.getValue());}boolean conflict=top>=.90f&&next>=top-.04f;boolean accept=!conflict&&top>=.94f;return new Result(accept?label:"",top,conflict);}
}
