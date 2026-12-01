package cn.shiguang.refra;
import java.util.*;
/** One gesture paints a fixed state once per photo, with explicit cancellation rollback. */
public final class DragPaint {
    private final Set<Long> before,visited=new HashSet<>();private final boolean selecting;
    public DragPaint(Set<Long> selected,long first){before=new LinkedHashSet<>(selected);selecting=!selected.contains(first);}
    public boolean enter(Set<Long> selected,long id){if(!visited.add(id))return false;if(selecting)selected.add(id);else selected.remove(id);return true;}
    public void cancel(Set<Long> selected){selected.clear();selected.addAll(before);}
    public static boolean crosses(float x0,float y0,float x1,float y1,float left,float top,float right,float bottom){if(left>=right||top>=bottom)return false;float lo=0,hi=1,dx=x1-x0,dy=y1-y0;float[] p={-dx,dx,-dy,dy},q={x0-left,right-x0,y0-top,bottom-y0};for(int i=0;i<4;i++){if(p[i]==0){if(q[i]<0)return false;}else{float t=q[i]/p[i];if(p[i]<0)lo=Math.max(lo,t);else hi=Math.min(hi,t);if(lo>hi)return false;}}return true;}
}
