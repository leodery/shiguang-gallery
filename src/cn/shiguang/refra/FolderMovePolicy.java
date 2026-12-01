package cn.shiguang.refra;

import java.text.Normalizer;
import java.security.MessageDigest;
import java.util.*;

/** Paths are relative to the existing MediaStore volume; never arbitrary filesystem paths. */
public final class FolderMovePolicy {
    public static final String ROOT="Pictures/拾光分类/";
    public static String destination(String label){if(label==null||label.trim().isEmpty())throw new IllegalArgumentException("尚未分类");String original=Normalizer.normalize(label.trim(),Normalizer.Form.NFC);if(PeopleCategories.isChild(original))return ROOT+original+"/";String clean=original.replaceAll("[\\\\/<>:\"|?*\\p{Cntrl}]","_").replaceAll("[. ]+$","").replaceAll("^[. ]+","");if(clean.isEmpty()||clean.equals(".")||clean.equals(".."))clean="其他";if(clean.codePointCount(0,clean.length())>40)clean=clean.substring(0,clean.offsetByCodePoints(0,40));if(!clean.equals(original)){try{byte[] sum=MessageDigest.getInstance("SHA-256").digest(original.getBytes("UTF-8"));clean+="_"+String.format(Locale.ROOT,"%02x%02x%02x",sum[0]&255,sum[1]&255,sum[2]&255);}catch(Exception e){throw new IllegalStateException(e);}}return ROOT+clean+"/";}
    public static boolean restorablePath(String path){if(path==null||path.startsWith("/")||path.contains("\\")||path.indexOf('\0')>=0||!path.endsWith("/"))return false;String[] parts=path.split("/");if(parts.length==0||!(parts[0].equals("DCIM")||parts[0].equals("Pictures")))return false;for(String part:parts)if(part.equals(".")||part.equals("..")||part.isEmpty())return false;return true;}
    public static boolean supportedMime(String mime){return "image/jpeg".equals(mime)||"image/png".equals(mime)||"image/webp".equals(mime);}
    public static final class Snapshot {
        public long id,size,date,generation;public String uri,path,name,mime;public int motion;
        public boolean sameSource(Snapshot b){return b!=null&&id==b.id&&size==b.size&&date==b.date&&generation==b.generation&&Objects.equals(uri,b.uri)&&Objects.equals(path,b.path)&&Objects.equals(name,b.name)&&Objects.equals(mime,b.mime);}
    }
    public interface Store {Snapshot read(String uri)throws Exception;boolean collision(Snapshot source,String path,String name)throws Exception;int update(String uri,String path,String name)throws Exception;}
    public interface Gate {boolean recordBeforeMutation();}
    public static final class Result {public final String state,message;public final Snapshot actual;Result(String s,String m,Snapshot a){state=s;message=m;actual=a;}}
    public static Result move(Snapshot expected,String target,String targetName,Store store,Gate gate){
        Snapshot fresh;try{fresh=store.read(expected.uri);}catch(Exception e){return new Result("FAILED","原图无法读取，未开始移动",null);}
        if(!expected.sameSource(fresh))return new Result("SKIPPED","照片自预览后有变化，请重新预览",fresh);
        if(fresh.motion!=MotionInfo.NONE)return new Result("SKIPPED","实况或实况状态待核验，保留原位置",fresh);
        if(!supportedMime(fresh.mime)||!restorablePath(fresh.path)||!restorablePath(target))return new Result("SKIPPED","格式或目录不在可核验范围",fresh);
        if(Objects.equals(fresh.path,target)&&Objects.equals(fresh.name,targetName))return new Result("UNCHANGED","已经在目标位置",fresh);
        try{if(store.collision(fresh,target,targetName))return new Result("SKIPPED","目标文件夹存在同名图片，未覆盖",fresh);}catch(Exception e){return new Result("FAILED","无法核验目标同名文件",fresh);}
        if(!gate.recordBeforeMutation())return new Result("STOP","无法持久记录操作，未开始移动",fresh);
        boolean reportedSuccess=false;try{reportedSuccess=store.update(expected.uri,target,targetName)==1;}catch(Exception ignored){}
        Snapshot actual;try{actual=store.read(expected.uri);}catch(Exception e){return new Result("UNKNOWN","提交后无法核验位置，请查看移动记录",null);}
        if(actual!=null&&actual.id==fresh.id&&actual.size==fresh.size&&Objects.equals(actual.mime,fresh.mime)&&Objects.equals(actual.path,target)&&Objects.equals(actual.name,targetName))return new Result("MOVED","已核验实际目标位置",actual);
        if(fresh.sameSource(actual))return new Result("FAILED",reportedSuccess?"系统报告更新成功，但实际位置未改变":"未移动，可能权限不足",actual);
        return new Result("UNKNOWN","实际状态与预期不一致，不自动重试",actual);
    }
}
