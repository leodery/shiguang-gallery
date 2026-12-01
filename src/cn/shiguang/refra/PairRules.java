package cn.shiguang.refra;
import java.util.*;
/** Explicit pair feedback, deliberately not generalized to unrelated photos. */
public final class PairRules {
    private final Map<String,Boolean> values=new HashMap<>();
    public static String key(String a,String b){if(a.compareTo(b)>0){String t=a;a=b;b=t;}return a.length()+":"+a+b;}
    public void put(String a,String b,boolean similar){if(a.equals(b))throw new IllegalArgumentException("same photo");values.put(key(a,b),similar);}
    public Boolean get(String a,String b){return values.get(key(a,b));}
    public boolean allowed(String a,String b){return !Boolean.FALSE.equals(get(a,b));}
    public boolean hasNegatives(){return values.containsValue(false);}
    public void remove(String a,String b){values.remove(key(a,b));}
}
