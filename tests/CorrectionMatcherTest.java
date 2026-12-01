package cn.shiguang.refra;
import java.util.*;
public class CorrectionMatcherTest {
 static int checks;static void ok(boolean b){checks++;if(!b)throw new AssertionError("check "+checks);}
 static float[] vector(float x,float y){float[] v=new float[512];v[0]=x;v[1]=y;return v;}
 public static void main(String[] args){float[] q=vector(1,0);List<CorrectionMatcher.Sample> s=new ArrayList<>();
 ok(CorrectionMatcher.match(q,s,"").label.isEmpty());
 s.add(new CorrectionMatcher.Sample("one","人物",q));
 ok(CorrectionMatcher.match(q,s,"").label.equals("人物"));
 ok(CorrectionMatcher.match(q,s,"one").label.isEmpty());
 ok(CorrectionMatcher.match(vector(0,1),s,"").label.isEmpty());
 ok(CorrectionMatcher.match(vector(.93f,.368f),s,"").label.isEmpty());
 s.add(new CorrectionMatcher.Sample("two","交通工具",q));
 ok(CorrectionMatcher.match(q,s,"").conflict);
 ok(CorrectionMatcher.match(q,s,"").label.isEmpty());
 s.remove(1);ok(CorrectionMatcher.match(q,s,"").label.equals("人物"));
 s.clear();ok(CorrectionMatcher.match(q,s,"").label.isEmpty());
 s.add(new CorrectionMatcher.Sample("one","风景照",vector(1,0)));s.add(new CorrectionMatcher.Sample("two","人物",vector(0,1)));
 ok(CorrectionMatcher.match(q,s,"").label.equals("风景照"));
 s.set(0,new CorrectionMatcher.Sample("one","人物",q));ok(CorrectionMatcher.match(q,s,"").label.equals("人物"));
 try{CorrectionMatcher.match(new float[512],s,"");throw new AssertionError();}catch(IllegalArgumentException e){checks++;}
 float[] bad=q.clone();bad[2]=Float.NaN;try{new CorrectionMatcher.Sample("bad","人物",bad);throw new AssertionError();}catch(IllegalArgumentException e){checks++;}
 ok(CorrectionMatcher.match(vector(100,0),s,"").label.equals("人物"));
 System.out.println("PASS: "+checks+" correction learning checks");}
}
