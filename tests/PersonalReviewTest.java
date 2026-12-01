package cn.shiguang.refra;
import java.util.*;
public class PersonalReviewTest {
    static int count=0;static void check(boolean b,String m){count++;if(!b)throw new AssertionError(m);}
    static ClusterIndex.Descriptor d(long hash){int[] g=new int[64];Arrays.fill(g,120);return new ClusterIndex.Descriptor(hash,1,new int[]{120,120,120},g);}
    public static void main(String[] args){
        check(SharedMediaPolicy.directImageId("content://media/external/images/media/123")==123,"original media URI");
        check(SharedMediaPolicy.directImageId("content://media/external_primary/images/media/456")==456,"primary volume");
        for(String uri:new String[]{"file:///sdcard/DCIM/IMG.jpg","content://com.vivo.gallery.fileprovider/images/123","content://media.evil.test/external/images/media/123","content://media/external/file/123","content://media/external/images/media/0","content://media/external/images/media/123?copy=1","content://media/external/images/media/123#copy","https://media/external/images/media/123","content://user@media/external/images/media/123","content://media/external/images/media/-1","content://media/external/images/media/99999999999999999999999"})check(SharedMediaPolicy.directImageId(uri)<0,"unverified URI protected: "+uri);
        check(MotionInfo.detect("GCamera:MotionPhoto=\"1\"",null)==MotionInfo.CONFIRMED,"public motion marker");
        check(MotionInfo.detect(null,"vivo{\"com.android.camera.livephoto\":\"abc\"}")==MotionInfo.SUSPECTED,"vendor marker protected");
        check(MotionInfo.protectedPhoto(MotionInfo.UNREADABLE),"unreadable format protected");
        ClusterIndex chain=new ClusterIndex(4);chain.add(d(0));chain.add(d(15));chain.add(d(255));check(chain.groups().size()==1&&chain.groups().get(0).size()==3,"nonrepresentative match included");
        ClusterIndex many=new ClusterIndex(4);for(int i=0;i<30;i++)many.add(d(1));check(many.groups().get(0).size()==30,"not limited to pairs");
        Random r=new Random(42);ArrayList<ClusterIndex.Descriptor> items=new ArrayList<>();ClusterIndex actual=new ClusterIndex(6);for(int i=0;i<250;i++){ClusterIndex.Descriptor f=d(i%3==0?r.nextInt(4096):r.nextLong());items.add(f);actual.add(f);}int[] parents=new int[items.size()];for(int i=0;i<parents.length;i++)parents[i]=i;for(int i=0;i<items.size();i++)for(int j=0;j<i;j++){ClusterIndex.Descriptor a=items.get(i),b=items.get(j);if(Similarity.match(a.hash,b.hash,a.aspect,b.aspect,a.rgb,b.rgb,a.gray,b.gray,6))parents[root(parents,i)]=root(parents,j);}Set<String> expected=new HashSet<>();Map<Integer,ArrayList<Integer>> map=new HashMap<>();for(int i=0;i<parents.length;i++)map.computeIfAbsent(root(parents,i),k->new ArrayList<>()).add(i);for(ArrayList<Integer> g:map.values())if(g.size()>1)expected.add(g.toString());Set<String> result=new HashSet<>();for(ArrayList<Integer> g:actual.groups())result.add(g.toString());check(result.equals(expected),"BK tree agrees with exhaustive matching");
        ClusterIndex large=new ClusterIndex(6);for(int i=0;i<4500;i++)large.add(d(r.nextLong()));check(large.groups()!=null,"4500 synthetic descriptors supported");
        System.out.println("PASS: "+count+" share identity, motion protection and clustering checks");
    }
    static int root(int[] p,int i){while(p[i]!=i)i=p[i];return i;}
}
