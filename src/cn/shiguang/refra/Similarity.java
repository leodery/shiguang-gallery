package cn.shiguang.refra;

/** Pure Java feature matching. Candidate edges are clustered by ClusterIndex, with optional pair constraints. */
public final class Similarity {
    public static long hash(int[] gray9x8) {
        long h=0; for(int y=0;y<8;y++) for(int x=0;x<8;x++) {
            h<<=1; if(gray9x8[y*9+x]>gray9x8[y*9+x+1]) h|=1;
        } return h;
    }
    public static boolean match(long a,long b,float aspectA,float aspectB,int[] rgbA,int[] rgbB,int[] grayA,int[] grayB,int radius) {
        if(Long.bitCount(a^b)>radius || Math.abs(aspectA-aspectB)/Math.max(aspectA,aspectB)>0.05f) return false;
        int color=0; for(int i=0;i<3;i++) color+=Math.abs(rgbA[i]-rgbB[i]);
        if(color>72) return false;
        long err=0; for(int i=0;i<64;i++){int d=grayA[i]-grayB[i];err+=d*d;}
        return err<=64L*28*28;
    }
}
