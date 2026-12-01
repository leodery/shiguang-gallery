package cn.shiguang.refra;
import java.util.*;
import java.io.*;
public class SimilarityFeedbackTest {
 static int count;static void ok(boolean b){count++;if(!b)throw new AssertionError("check "+count);}
 static ClusterIndex.Descriptor d(long h){int[] gray=new int[64];Arrays.fill(gray,120);return new ClusterIndex.Descriptor(h,1,new int[]{120,120,120},gray);}
 static boolean together(ClusterIndex c,int a,int b){for(List<Integer> g:c.groups())if(g.contains(a)&&g.contains(b))return true;return false;}
 public static void main(String[] args)throws Exception{
  byte[] bytes="actual file content".getBytes("UTF-8");String hash=ContentDigest.sha256(new ByteArrayInputStream(bytes),()->false);
  ok(hash.equals(ContentDigest.sha256(new ByteArrayInputStream(bytes.clone()),()->false)));
  byte[] different=bytes.clone();different[0]^=1;ok(!hash.equals(ContentDigest.sha256(new ByteArrayInputStream(different),()->false)));
  ok(ContentDigest.sha256(new ByteArrayInputStream(new byte[0]),()->false).equals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"));
  try{ContentDigest.sha256(new ByteArrayInputStream(bytes),()->true);throw new AssertionError();}catch(InterruptedIOException e){count++;}
  try{ContentDigest.sha256(null,()->false);throw new AssertionError();}catch(IOException e){count++;}
  PairRules rules=new PairRules();rules.put("A","C",false);ok(!rules.allowed("C","A"));ok(rules.allowed("A","B"));ok(!PairRules.key("a","bc").equals(PairRules.key("ab","c")));ok(PairRules.key("a","b").equals(PairRules.key("b","a")));
  String[] names={"A","B","C"};ClusterIndex chain=new ClusterIndex(4,(a,b)->rules.allowed(names[a],names[b]),true);chain.add(d(0));chain.add(d(15));chain.add(d(255));chain.connectCandidates();ok(!together(chain,0,2));ok(together(chain,0,1));
  ok(!chain.link(0,2));
  ClusterIndex positiveFirst=new ClusterIndex(4,(a,b)->rules.allowed(names[a],names[b]),true);positiveFirst.add(d(0));positiveFirst.add(d(15));positiveFirst.add(d(255));ok(positiveFirst.link(1,2));positiveFirst.connectCandidates();ok(together(positiveFirst,1,2));ok(!together(positiveFirst,0,2));
  rules.remove("C","A");ok(!rules.hasNegatives());ClusterIndex restored=new ClusterIndex(4,(a,b)->rules.allowed(names[a],names[b]),true);restored.add(d(0));restored.add(d(15));restored.add(d(255));restored.connectCandidates();ok(together(restored,0,2));
  rules.put("A","C",true);ok(Boolean.TRUE.equals(rules.get("C","A")));rules.put("C","A",false);ok(Boolean.FALSE.equals(rules.get("A","C")));
  ClusterIndex unreadable=new ClusterIndex(6,null,true);unreadable.add(null);unreadable.add(null);unreadable.connectCandidates();ok(unreadable.groups().isEmpty());ok(unreadable.link(0,1));ok(together(unreadable,0,1));
  ClusterIndex thirty=new ClusterIndex(6,null,true);for(int i=0;i<30;i++)thirty.add(d(123));thirty.connectCandidates();ok(thirty.groups().get(0).size()==30);
  ClusterIndex manual=new ClusterIndex(4,null,true);manual.add(d(0));manual.add(d(-1));manual.connectCandidates();ok(manual.groups().isEmpty());ok(manual.link(0,1));ok(together(manual,0,1));
  // Original and inset descriptors for one photo never create two photo entries.
  ClusterIndex variants=new ClusterIndex(4,(a,b)->rules.allowed(names[a/2],names[b/2]),true);for(int i=0;i<6;i++)variants.add(d(0));for(int i=0;i<6;i+=2)variants.link(i,i+1);variants.connectCandidates();ok(!together(variants,0,4));for(List<Integer> g:variants.groups()){Set<Integer> ids=new HashSet<>();for(int id:g)ids.add(id/2);ok(ids.size()<3);}
  Random random=new Random(7);ClusterIndex large=new ClusterIndex(6,null,true);for(int i=0;i<9000;i++)large.add(d(random.nextLong()));large.connectCandidates();ok(large.groups()!=null);
  System.out.println("PASS: "+count+" content hash, pair feedback, constrained groups, variants and 9000 descriptor checks");
 }
}
