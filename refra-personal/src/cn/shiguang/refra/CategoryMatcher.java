package cn.shiguang.refra;

/** Cosine similarity is a matching score, never a calibrated probability. */
public final class CategoryMatcher {
    public static final class Match {public final int first,second;public final float score,margin;public final boolean review;Match(int a,int b,float s,float m){first=a;second=b;score=s;margin=m;review=s<.18f||m<.012f;}}
    public static Match match(float[] embedding,float[][] categories){if(embedding.length!=512||categories.length<2)throw new IllegalArgumentException("Invalid embedding shape");double norm=0;for(float f:embedding){if(!Float.isFinite(f))throw new IllegalArgumentException("Invalid embedding value");norm+=f*f;}if(norm<1e-12)throw new IllegalArgumentException("Empty embedding");norm=Math.sqrt(norm);int first=-1,second=-1;float top=-Float.MAX_VALUE,next=-Float.MAX_VALUE;for(int c=0;c<categories.length;c++){if(categories[c].length!=512)throw new IllegalArgumentException("Invalid category shape");double dot=0;for(int i=0;i<512;i++)dot+=embedding[i]/norm*categories[c][i];float score=(float)dot;if(score>top){next=top;second=first;top=score;first=c;}else if(score>next){next=score;second=c;}}return new Match(first,second,top,top-next);}
}
