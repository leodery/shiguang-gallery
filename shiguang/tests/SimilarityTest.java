import cn.shiguang.album.Similarity;
public class SimilarityTest {
  static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
  public static void main(String[] args){
    int[] down=new int[72],up=new int[72];for(int y=0;y<8;y++)for(int x=0;x<9;x++){down[y*9+x]=255-x*20;up[y*9+x]=x*20;}
    check(Similarity.hash(down)==-1L,"all descending");check(Similarity.hash(up)==0L,"all ascending");
    int[] rgb={120,130,140},gray=new int[64];java.util.Arrays.fill(gray,120);
    check(Similarity.match(0,0,1,1,rgb,rgb,gray,gray,6),"identical accepted");
    check(Similarity.match(0,63,1,1,rgb,rgb,gray,gray,6),"threshold inclusive");
    check(!Similarity.match(0,127,1,1,rgb,rgb,gray,gray,6),"over threshold rejected");
    check(!Similarity.match(0,0,1,1.3f,rgb,rgb,gray,gray,6),"aspect rejected");
    check(!Similarity.match(0,0,1,1,rgb,new int[]{0,0,0},gray,gray,6),"different colors rejected");
    int[] different=new int[64];java.util.Arrays.fill(different,200);
    check(!Similarity.match(0,0,1,1,rgb,rgb,gray,different,6),"different image rejected");
    System.out.println("PASS: 8 similarity boundary checks");
  }
}
