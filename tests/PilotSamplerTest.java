package cn.shiguang.refra;
import java.util.*;
public class PilotSamplerTest {
 static int count;static void ok(boolean b){count++;if(!b)throw new AssertionError("check "+count);}
 public static void main(String[] args){List<PilotSampler.Item> photos=new ArrayList<>();for(int i=0;i<4000;i++)photos.add(new PilotSampler.Item("photo"+i,i%5==0?"截图":"相机",i));
 List<String> chosen=PilotSampler.select(photos,200);ok(chosen.size()==200);ok(new HashSet<>(chosen).size()==200);ok(chosen.equals(PilotSampler.select(photos,200)));
 Set<String> sources=new HashSet<>();Set<Integer> periods=new HashSet<>();for(String id:chosen){int n=Integer.parseInt(id.substring(5));sources.add(n%5==0?"截图":"相机");periods.add(n/500);}ok(sources.size()==2);ok(periods.size()==8);
 Collections.reverse(photos);ok(chosen.equals(PilotSampler.select(photos,200)));
 ok(PilotSampler.select(photos.subList(0,19),200).size()==19);ok(PilotSampler.select(Collections.emptyList(),200).isEmpty());ok(PilotSampler.select(photos,0).isEmpty());
 photos.add(photos.get(0));ok(new HashSet<>(PilotSampler.select(photos,5000)).size()==4000);ok(PilotSampler.select(photos,5000).size()==4000);
 Set<String> sample=new HashSet<>(chosen),available=new HashSet<>(chosen),confirmed=new HashSet<>();ok(!PilotSampler.ready(sample,available,confirmed));confirmed.addAll(sample);ok(PilotSampler.ready(sample,available,confirmed));confirmed.remove(chosen.get(0));ok(!PilotSampler.ready(sample,available,confirmed));confirmed.addAll(sample);available.remove(chosen.get(0));ok(!PilotSampler.ready(sample,available,confirmed));ok(!PilotSampler.ready(Collections.emptySet(),available,confirmed));
 ok(!PilotSampler.eligibleForRemainder(chosen.get(0),sample,Collections.emptySet()));ok(!PilotSampler.eligibleForRemainder("manual",sample,new HashSet<>(Arrays.asList("manual"))));ok(PilotSampler.eligibleForRemainder("new",sample,confirmed));
 try{PilotSampler.select(photos,-1);throw new AssertionError();}catch(IllegalArgumentException e){count++;}
 List<PilotSampler.Item> ties=new ArrayList<>();for(int i=0;i<300;i++)ties.add(new PilotSampler.Item("tie"+i,null,0));ok(PilotSampler.select(ties,200).size()==200);
 System.out.println("PASS: "+count+" pilot sampling, diversity strata, resume identity and release-gate checks");}
}
