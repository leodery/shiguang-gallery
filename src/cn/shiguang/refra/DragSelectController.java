package cn.shiguang.refra;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;
final class DragSelectController {
    final ReviewActivity a;final ArrayList<Cell> cells=new ArrayList<>();DragPaint paint;float x,y;boolean active;int sourceSize;
    static class Cell {ReviewActivity.Photo photo;View image,cell;CheckBox check;}
    DragSelectController(ReviewActivity a){this.a=a;}
    void resetViews(){cells.clear();}
    void register(ReviewActivity.Photo photo,View image,View cell,CheckBox check){Cell c=new Cell();c.photo=photo;c.image=image;c.cell=cell;c.check=check;cells.add(c);style(c);}
    void style(Cell c){boolean selected=a.selection.contains(c.photo.id);if(c.check!=null){c.check.setChecked(selected);c.check.setText(selected?"已选":"选择");}GradientDrawable d=a.bg(selected?0xffe1f1e8:0xffffffff,10);d.setStroke(a.dp(selected?2:1),selected?a.GREEN:0xffd8dfda);c.cell.setBackground(d);}
    boolean visible(View image,Rect r){if(!image.isShown())return false;int[] pos=new int[2],viewport=new int[2];image.getLocationOnScreen(pos);a.scroll.getLocationOnScreen(viewport);r.set(pos[0],pos[1],pos[0]+image.getWidth(),pos[1]+image.getHeight());return r.intersect(viewport[0],viewport[1],viewport[0]+a.scroll.getWidth(),viewport[1]+a.scroll.getHeight());}
    Cell at(float px,float py){Rect r=new Rect();for(Cell c:cells)if(visible(c.image,r)&&r.contains((int)px,(int)py))return c;return null;}
    void start(long id){paint=new DragPaint(a.selection,id);active=true;paint.enter(a.selection,id);a.scroll.requestDisallowInterceptTouchEvent(true);refresh();a.ui.removeCallbacks(tick);a.ui.postDelayed(tick,24);}
    void longPress(ReviewActivity.Photo p){if(a.busy||a.scanning)return;a.selectionMode=true;start(p.id);a.renderAtSamePosition();}
    void refresh(){for(Cell c:cells)style(c);a.updateSelectionCount();}
    void stroke(float nx,float ny){Rect r=new Rect();boolean changed=false;for(Cell c:cells)if(visible(c.image,r)&&DragPaint.crosses(x,y,nx,ny,r.left,r.top,r.right,r.bottom))changed|=paint.enter(a.selection,c.photo.id);x=nx;y=ny;if(changed)refresh();}
    boolean touch(MotionEvent e){int action=e.getActionMasked();if(action==MotionEvent.ACTION_DOWN){x=e.getRawX();y=e.getRawY();if(a.page==2&&a.selectionMode&&!a.busy&&!a.scanning){Cell c=at(x,y);if(c!=null){start(c.photo.id);return true;}}return false;}if(!active)return false;if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_POINTER_DOWN){finish(true);return true;}if(action==MotionEvent.ACTION_MOVE){stroke(e.getRawX(),e.getRawY());return true;}if(action==MotionEvent.ACTION_UP){stroke(e.getRawX(),e.getRawY());finish(false);return true;}return true;}
    final Runnable tick=new Runnable(){public void run(){if(!active||a.dead)return;int[] location=new int[2];a.scroll.getLocationOnScreen(location);int edge=a.dp(52),direction=y<location[1]+edge?-1:y>location[1]+a.scroll.getHeight()-edge?1:0;if(direction!=0){int before=a.scroll.getScrollY();a.scroll.scrollBy(0,direction*a.dp(12));if(before==a.scroll.getScrollY()&&direction>0&&a.limit<sourceSize){a.limit=Math.min(sourceSize,a.limit+36);a.renderAtSamePosition();}else stroke(x,y);}a.ui.postDelayed(this,24);}};
    void finish(boolean cancel){if(!active)return;if(cancel)paint.cancel(a.selection);active=false;paint=null;a.ui.removeCallbacks(tick);a.scroll.requestDisallowInterceptTouchEvent(false);refresh();}
}
