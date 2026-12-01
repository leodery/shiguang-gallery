package cn.shiguang.refra;
import java.util.*;
/** Face embeddings only. Threshold is conservative and not a calibrated identity probability. */
public final class FaceIdentityMatcher {
    public static final float THRESHOLD=.65f,GAP=.08f;
    public static final class Profile {public final String label;public final float[] vector;public Profile(String label,float[] vector){this.label=label;this.vector=CorrectionMatcher.normalize(vector);}}
    public static String match(float[] embedding,List<Profile> profiles){float[] q=CorrectionMatcher.normalize(embedding);Map<String,Float> topByRole=new HashMap<>();for(Profile p:profiles){float dot=0;for(int i=0;i<512;i++)dot+=q[i]*p.vector[i];topByRole.put(p.label,Math.max(topByRole.getOrDefault(p.label,-1f),dot));}String label="";float top=-1,second=-1;for(Map.Entry<String,Float> e:topByRole.entrySet()){if(e.getValue()>top){second=top;top=e.getValue();label=e.getKey();}else second=Math.max(second,e.getValue());}return top>=THRESHOLD&&top-second>=GAP?label:"";}
    public static String classify(List<String> roles){if(roles.isEmpty())return "";boolean self=false,other=false;String first=roles.get(0);boolean allSame=!first.isEmpty();for(String role:roles){self|=role.equals("人物/我自己");other|=!role.equals("人物/我自己");allSame&=role.equals(first);}if(allSame)return first;if(self&&other)return "人物/我们的合照";return "人物";}
}
