package cn.shiguang.refra;

import java.util.regex.*;
/** Metadata-only detection. Absence of public metadata cannot prove a photo is static. */
public final class MotionInfo {
    public static final int NONE=0,CONFIRMED=1,SUSPECTED=2,UNREADABLE=3;
    public static int detect(String xmp,String comment){
        String s=(xmp==null?"":xmp)+"\n"+(comment==null?"":comment);
        if(Pattern.compile("(?:GCamera|Camera):(?:MotionPhoto|MicroVideo)\\s*=\\s*[\"']1[\"']",Pattern.CASE_INSENSITIVE).matcher(s).find()||Pattern.compile("<(?:GCamera|Camera):(?:MotionPhoto|MicroVideo)>\\s*1\\s*</",Pattern.CASE_INSENSITIVE).matcher(s).find())return CONFIRMED;
        if(Pattern.compile("(?:MotionPhoto|MicroVideo|motionphoto|livephoto|live_photo|MotionPhoto_Data|video/mp4)",Pattern.CASE_INSENSITIVE).matcher(s).find())return SUSPECTED;
        return NONE;
    }
    public static boolean protectedPhoto(int status){return status!=NONE;}
    public static String label(int status){return status==CONFIRMED?"实况（标准标记）":status==SUSPECTED?"疑似实况":status==UNREADABLE?"实况状态待核验":"未发现实况标记";}
}
