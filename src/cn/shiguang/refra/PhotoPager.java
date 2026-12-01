package cn.shiguang.refra;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** A single dialog for a whole group/category. Only the current bitmap is retained. */
final class PhotoPager {
    final ReviewActivity a;final ArrayList<ReviewActivity.Photo> items;final ReviewActivity.Group group;final Dialog dialog;
    int index;volatile int token=0;volatile boolean shown=false;Bitmap current;
    TextView title,info;Button keep,only,previous,next,live;ReviewActivity.ZoomImage image;
    PhotoPager(ReviewActivity a,ArrayList<ReviewActivity.Photo> items,int start,ReviewActivity.Group group){this.a=a;this.items=new ArrayList<>(items);this.index=Math.max(0,Math.min(start,items.size()-1));this.group=group;dialog=new Dialog(a,android.R.style.Theme_Material_Light_NoActionBar_Fullscreen);}
    void show(){if(items.isEmpty())return;LinearLayout root=a.column();root.setBackgroundColor(a.INK);root.setPadding(a.dp(14),0,a.dp(14),0);root.setOnApplyWindowInsetsListener((v,in)->{Insets b=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(a.dp(14)+b.left,b.top,a.dp(14)+b.right,b.bottom);return in;});title=a.text("",17,Color.WHITE);root.addView(title);info=a.text("",12,Color.WHITE);root.addView(info);image=a.new ZoomImage(a);image.setContentDescription("照片大图：原始缩放下左右滑动翻页，双指缩放后拖动");image.onSwipe=direction->move(direction);root.addView(image,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout controls=a.column();ScrollView actionsScroll=new ScrollView(a);actionsScroll.setFillViewport(false);actionsScroll.addView(controls);root.addView(actionsScroll,new LinearLayout.LayoutParams(-1,a.dp(280)));
        LinearLayout arrows=new LinearLayout(a);previous=a.button("上一张",()->move(-1),false);next=a.button("下一张",()->move(1),false);arrows.addView(previous,new LinearLayout.LayoutParams(0,a.dp(48),1));arrows.addView(next,new LinearLayout.LayoutParams(0,a.dp(48),1));controls.addView(arrows);
        controls.addView(a.text("左右滑动翻页 · 双指缩放 · 每组至少保留一张",12,Color.WHITE));
        if(group!=null){LinearLayout actions=new LinearLayout(a);keep=a.button("",this::toggle,false);only=a.button("只留这张",this::keepOnly,true);actions.addView(keep,new LinearLayout.LayoutParams(0,a.dp(48),1));actions.addView(only,new LinearLayout.LayoutParams(0,a.dp(48),1));controls.addView(actions);}
        live=a.button("在系统相册查看实况",this::openSystem,false);controls.addView(live);
        Button edit=a.button("修图 / ReFra 编辑",()->{ReviewActivity.Photo p=items.get(index);dialog.dismiss();a.openEditor(p);},false);controls.addView(edit);
        controls.addView(a.button("纠正相似判断 / 设置参照",()->a.similarities.correct(items.get(index),dialog::dismiss),false));
        controls.addView(a.button("改分类 / 标记待复核",()->a.ai.correct(items.get(index),this::refresh),false));
        controls.addView(a.button("记住这张脸：自己 / 朋友 / 家人",()->a.faces.enroll(items.get(index),this::refresh),false));
        controls.addView(a.button("返回列表",dialog::dismiss,false));dialog.setContentView(root);dialog.setOnDismissListener(v->{shown=false;token++;image.setPhoto(null);if(current!=null){current.recycle();current=null;}a.render();});dialog.show();shown=true;root.requestApplyInsets();load();}
    void move(int direction){int target=index+direction;if(target<0||target>=items.size()){a.toast(target<0?"已经是第一张":"已经是最后一张");return;}index=target;load();}
    void refresh(){ReviewActivity.Photo p=items.get(index);title.setText((group==null?"浏览照片":"相似组对比")+"  "+(index+1)+" / "+items.size());info.setText(p.name+"\n"+(p.readOnly?"分享副本（不能清理原图）":MotionInfo.label(p.motion))+"  ·  "+a.size(p.size)+"\n位置："+(p.path==null?"分享内容或路径不可读取":p.path)+(a.ai.label(p).isEmpty()?"":" · 标签："+a.ai.label(p))+(a.ai.needsReview(p)?" · 待复核":"")+(a.removed.contains(p.id)?"  ·  待清理":"  ·  保留"));previous.setEnabled(index>0);next.setEnabled(index<items.size()-1);live.setVisibility(a.protectedPhoto(p)?View.VISIBLE:View.GONE);if(group!=null){keep.setText(a.removed.contains(p.id)?"改为保留":"标记待清理");keep.setEnabled(!a.protectedPhoto(p));}}
    void load(){refresh();int request=++token;ReviewActivity.Photo p=items.get(index);image.setPhoto(null);if(current!=null){current.recycle();current=null;}a.worker.execute(()->{if(!shown||request!=token||a.dead)return;try{Bitmap b=a.decode(p,2400);a.ui.post(()->{if(a.dead||!shown||request!=token){b.recycle();return;}current=b;image.setPhoto(b);});}catch(Exception|OutOfMemoryError e){a.ui.post(()->{if(shown&&request==token)a.toast("图片无法加载，可继续翻页");});}});}
    void toggle(){ReviewActivity.Photo p=items.get(index);if(a.protectedPhoto(p)){a.toast("实况或待核验照片已保护，请在系统相册处理");return;}if(a.removed.contains(p.id))a.removed.remove(p.id);else{long retained=group.items.stream().filter(q->!a.removed.contains(q.id)).count();if(retained<=1){a.toast("每组至少保留一张");return;}a.removed.add(p.id);}a.persistChoices();refresh();}
    void keepOnly(){ReviewActivity.Photo keepPhoto=items.get(index);int protectedCount=0;for(ReviewActivity.Photo p:group.items){if(p.id==keepPhoto.id||a.protectedPhoto(p)){a.removed.remove(p.id);if(p.id!=keepPhoto.id&&a.protectedPhoto(p))protectedCount++;}else a.removed.add(p.id);}a.persistChoices();refresh();if(protectedCount>0)a.toast("已保留当前照片，另有 "+protectedCount+" 张实况/待核验照片受保护");}
    void openSystem(){ReviewActivity.Photo p=items.get(index);try{Intent intent=new Intent(Intent.ACTION_VIEW).setDataAndType(p.uri,"image/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);a.startActivity(intent);}catch(ActivityNotFoundException e){a.toast("未找到系统相册查看程序");}}
}
