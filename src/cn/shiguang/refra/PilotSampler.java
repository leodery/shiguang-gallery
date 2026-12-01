package cn.shiguang.refra;
import java.util.*;
/** Deterministic sampling across source folders and date quantiles; no visual diversity claim. */
public final class PilotSampler {
    public static final class Item {public final String id,source;public final long date;public Item(String id,String source,long date){this.id=id;this.source=source==null?"其他":source;this.date=date;}}
    public static List<String> select(List<Item> input,int limit){
        if(limit<0)throw new IllegalArgumentException("limit");Map<String,Item> unique=new LinkedHashMap<>();for(Item item:input)unique.putIfAbsent(item.id,item);
        List<Item> all=new ArrayList<>(unique.values());all.sort(Comparator.comparingLong((Item x)->x.date).thenComparing(x->x.id));
        Map<String,List<Item>> buckets=new TreeMap<>();for(int i=0;i<all.size();i++){Item item=all.get(i);String key=item.source+":"+(i*8/Math.max(1,all.size()));buckets.computeIfAbsent(key,k->new ArrayList<>()).add(item);}
        List<String> result=new ArrayList<>();int round=0;while(result.size()<Math.min(limit,all.size())){boolean added=false;for(List<Item> bucket:buckets.values()){if(round<bucket.size()){result.add(bucket.get(round).id);added=true;if(result.size()==limit)break;}}if(!added)break;round++;}return result;
    }
    public static boolean ready(Set<String> sample,Set<String> available,Set<String> confirmed){return !sample.isEmpty()&&available.containsAll(sample)&&confirmed.containsAll(sample);}
    public static boolean eligibleForRemainder(String id,Set<String> sample,Set<String> confirmed){return !sample.contains(id)&&!confirmed.contains(id);}
}
