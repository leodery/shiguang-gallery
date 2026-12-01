package cn.shiguang.album;
import java.util.*;
public class UpgradeTest {
    static int assertions=0;static void check(boolean ok,String m){assertions++;if(!ok)throw new AssertionError(m);}
    static ClusterIndex.Descriptor d(long hash){int[] gray=new int[64];Arrays.fill(gray,120);return new ClusterIndex.Descriptor(hash,1,new int[]{120,120,120},gray);}
    static Set<String> canonical(ArrayList<ArrayList<Integer>> groups){Set<String> out=new HashSet<>();for(ArrayList<Integer> g:groups){Collections.sort(g);out.add(g.toString());}return out;}
    static int root(int[] parent,int n){while(parent[n]!=n)n=parent[n];return n;}
    public static void main(String[] args){
        check(MotionInfo.detect("<rdf:Description GCamera:MotionPhoto=\"1\"/>",null)==MotionInfo.CONFIRMED,"modern motion metadata");
        check(MotionInfo.detect("<Camera:MicroVideo>1</Camera:MicroVideo>",null)==MotionInfo.CONFIRMED,"legacy element");
        check(MotionInfo.detect(null,"vivo{\"com.android.camera.livephoto\":\"1234abc\"}")==MotionInfo.SUSPECTED,"vendor live metadata is protected, not declared verified");
        check(MotionInfo.detect("<GCamera:MotionPhoto=\"0\"/>",null)==MotionInfo.SUSPECTED,"ambiguous motion metadata protected");
        check(MotionInfo.detect(null,"normal comment")==MotionInfo.NONE,"plain photo");
        check(MotionInfo.protectedPhoto(MotionInfo.UNREADABLE),"unreadable metadata protected");
        ClusterIndex chain=new ClusterIndex(4);chain.add(d(0));chain.add(d(15));chain.add(d(255));check(chain.groups().size()==1&&chain.groups().get(0).size()==3,"all three linked photos grouped, including nonrepresentative match");
        ClusterIndex identical=new ClusterIndex(4);for(int i=0;i<30;i++)identical.add(d(123));check(identical.groups().get(0).size()==30,"not capped at two photos");
        Random random=new Random(17);ArrayList<ClusterIndex.Descriptor> input=new ArrayList<>();ClusterIndex tested=new ClusterIndex(6);for(int i=0;i<300;i++){ClusterIndex.Descriptor desc=d(i%3==0?random.nextInt(4096):random.nextLong());input.add(desc);tested.add(desc);}int[] parent=new int[input.size()];for(int i=0;i<parent.length;i++)parent[i]=i;for(int i=0;i<input.size();i++)for(int j=0;j<i;j++){ClusterIndex.Descriptor x=input.get(i),y=input.get(j);if(Similarity.match(x.hash,y.hash,x.aspect,y.aspect,x.rgb,y.rgb,x.gray,y.gray,6))parent[root(parent,i)]=root(parent,j);}Map<Integer,ArrayList<Integer>> expected=new HashMap<>();for(int i=0;i<parent.length;i++)expected.computeIfAbsent(root(parent,i),k->new ArrayList<>()).add(i);ArrayList<ArrayList<Integer>> expectedGroups=new ArrayList<>();for(ArrayList<Integer> g:expected.values())if(g.size()>1)expectedGroups.add(g);check(canonical(tested.groups()).equals(canonical(expectedGroups)),"BK tree matches exhaustive all-pairs grouping");
        long start=System.nanoTime();ClusterIndex large=new ClusterIndex(6);for(int i=0;i<4500;i++)large.add(d(random.nextLong()));System.out.println("4500 synthetic descriptors indexed in "+((System.nanoTime()-start)/1000000)+" ms (desktop; excludes photo decoding)");
        QueuePlan q=new QueuePlan();ArrayList<String> ids=new ArrayList<>();for(int i=0;i<4500;i++)ids.add("photo-"+i);q.start(ids,"provider|model");check(q.pending.size()==4500&&q.total==4500,"queue accepts 4500 photos");q.begin("photo-0");q.finish("photo-0");check(q.completed==1&&q.pending.size()==4499,"completed request removed");q.begin("photo-1");q.recover();check(q.uncertain.contains("photo-1")&&!q.pending.contains("photo-1")&&q.inFlight.isEmpty(),"process interruption never auto-retries uncertain paid request");q.retryUncertain();check(q.pending.contains("photo-1")&&q.uncertain.isEmpty(),"explicit retry restores uncertain request");q.skipCached("photo-1");check(q.completed==2&&!q.pending.contains("photo-1"),"cached success skips duplicate upload");q.begin("photo-2");q.uncertain();q.discard();check(q.pending.isEmpty()&&q.uncertain.contains("photo-2"),"cancel preserves uncertainty ledger");boolean rejected=false;try{q.begin("missing");}catch(IllegalStateException e){rejected=true;}check(rejected,"invalid transition rejected");
        System.out.println("PASS: "+assertions+" motion, full clustering, and durable queue checks");
    }
}
