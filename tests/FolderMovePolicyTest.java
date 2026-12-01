package cn.shiguang.refra;

import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.io.*;

/** Real temporary-file moves behind the same safety state machine; not a MediaStore device test. */
public class FolderMovePolicyTest {
    static int count;static void check(boolean ok,String text){count++;if(!ok)throw new AssertionError(text);}
    static FolderMovePolicy.Snapshot copy(FolderMovePolicy.Snapshot s){FolderMovePolicy.Snapshot n=new FolderMovePolicy.Snapshot();n.id=s.id;n.uri=s.uri;n.path=s.path;n.name=s.name;n.mime=s.mime;n.size=s.size;n.date=s.date;n.generation=s.generation;n.motion=s.motion;return n;}
    static class FilesystemStore implements FolderMovePolicy.Store {
        final Path root;FolderMovePolicy.Snapshot current;int updates=0;boolean noop=false,throwAfter=false,failReadAfter=false,raceCollision=false,renameUnexpected=false;
        FilesystemStore()throws Exception{Path base=Paths.get(System.getProperty("user.dir"),"work","refra-personal","build","filesystem-tests");Files.createDirectories(base);root=Files.createTempDirectory(base,"refra-move-test-");current=new FolderMovePolicy.Snapshot();current.id=7;current.uri="content://media/external/images/media/7";current.path="DCIM/Camera/";current.name="sample.jpg";current.mime="image/jpeg";current.size=8;current.date=100;current.generation=10;Path path=path(current.path,current.name);Files.createDirectories(path.getParent());Files.write(path,new byte[]{(byte)255,(byte)216,1,2,3,4,(byte)255,(byte)217});}
        Path path(String dir,String name){return root.resolve(dir).resolve(name);}
        public FolderMovePolicy.Snapshot read(String uri)throws Exception{if(failReadAfter&&updates>0)throw new IOException("unavailable");return copy(current);}
        public boolean collision(FolderMovePolicy.Snapshot s,String dir,String name){return Files.exists(path(dir,name));}
        public int update(String uri,String dir,String name)throws Exception{updates++;if(noop)return 1;Path dest=path(dir,renameUnexpected?"renamed.jpg":name);Files.createDirectories(dest.getParent());if(raceCollision)Files.write(dest,new byte[]{9});Files.move(path(current.path,current.name),dest);current.path=dir;current.name=dest.getFileName().toString();current.date++;current.generation++;if(throwAfter)throw new IOException("provider reported an error after moving");return 1;}
        byte[] bytes()throws Exception{return Files.readAllBytes(path(current.path,current.name));}
    }
    public static void main(String[] args)throws Exception{
        String target=FolderMovePolicy.destination("人物");check(target.equals("Pictures/拾光分类/人物/"),"real destination path");
        check(FolderMovePolicy.restorablePath(target)&&FolderMovePolicy.restorablePath("DCIM/Camera/"),"allowed same-volume folders");
        for(String path:new String[]{"/sdcard/DCIM/","Pictures/../DCIM/","Pictures//secret/","Android/data/app/","Download/","Pictures\\outside/"})check(!FolderMovePolicy.restorablePath(path),"unverified restore path rejected");
        String a=FolderMovePolicy.destination("../../outside"),b=FolderMovePolicy.destination("a/b"),c=FolderMovePolicy.destination("a\\b");check(FolderMovePolicy.restorablePath(a)&&!a.contains("/../"),"label cannot escape root");check(!b.equals(c),"sanitized labels do not merge silently");check(!FolderMovePolicy.destination(".hidden").substring(FolderMovePolicy.ROOT.length()).startsWith("."),"visible album folder");
        FilesystemStore ok=new FilesystemStore();FolderMovePolicy.Snapshot before=copy(ok.current);byte[] original=ok.bytes();final boolean[] recorded={false};FolderMovePolicy.Result done=FolderMovePolicy.move(before,target,before.name,ok,()->{recorded[0]=true;return true;});check(done.state.equals("MOVED")&&recorded[0]&&ok.updates==1,"actual move requires prior recording and verified target");check(Arrays.equals(original,ok.bytes())&&!Files.exists(ok.path(before.path,before.name)),"bytes preserved and source physically moved");
        FolderMovePolicy.Result undo=FolderMovePolicy.move(done.actual,before.path,before.name,ok,()->true);check(undo.state.equals("MOVED")&&Files.exists(ok.path(before.path,before.name))&&Arrays.equals(original,ok.bytes()),"restore original folder and exact payload");
        FilesystemStore gate=new FilesystemStore();check(FolderMovePolicy.move(copy(gate.current),target,gate.current.name,gate,()->false).state.equals("STOP")&&gate.updates==0,"journal failure never mutates file");
        FilesystemStore conflict=new FilesystemStore();Files.createDirectories(conflict.path(target,"x").getParent());Files.write(conflict.path(target,conflict.current.name),new byte[]{9});check(FolderMovePolicy.move(copy(conflict.current),target,conflict.current.name,conflict,()->true).state.equals("SKIPPED")&&conflict.updates==0,"collision never overwrites destination");
        FilesystemStore changed=new FilesystemStore();FolderMovePolicy.Snapshot stale=copy(changed.current);changed.current.generation++;check(FolderMovePolicy.move(stale,target,stale.name,changed,()->true).state.equals("SKIPPED")&&changed.updates==0,"generation changed since preview");
        for(int motion:new int[]{MotionInfo.CONFIRMED,MotionInfo.SUSPECTED,MotionInfo.UNREADABLE}){FilesystemStore live=new FilesystemStore();live.current.motion=motion;check(FolderMovePolicy.move(copy(live.current),target,live.current.name,live,()->true).state.equals("SKIPPED")&&live.updates==0,"motion and unknown photos protected");}
        FilesystemStore noop=new FilesystemStore();noop.noop=true;check(FolderMovePolicy.move(copy(noop.current),target,noop.current.name,noop,()->true).state.equals("FAILED"),"HTTP/update success is not proof of physical move");
        FilesystemStore throwsAfter=new FilesystemStore();throwsAfter.throwAfter=true;check(FolderMovePolicy.move(copy(throwsAfter.current),target,throwsAfter.current.name,throwsAfter,()->true).state.equals("MOVED"),"verify actual success after provider exception");
        FilesystemStore lost=new FilesystemStore();lost.failReadAfter=true;check(FolderMovePolicy.move(copy(lost.current),target,lost.current.name,lost,()->true).state.equals("UNKNOWN"),"unconfirmed mutation never reported successful");
        FilesystemStore race=new FilesystemStore();race.raceCollision=true;check(FolderMovePolicy.move(copy(race.current),target,race.current.name,race,()->true).state.equals("FAILED")&&Files.exists(race.path(race.current.path,race.current.name)),"late collision preserves original");
        FilesystemStore renamed=new FilesystemStore();renamed.renameUnexpected=true;check(FolderMovePolicy.move(copy(renamed.current),target,renamed.current.name,renamed,()->true).state.equals("UNKNOWN"),"unexpected provider rename requires review");
        FilesystemStore unsupported=new FilesystemStore();unsupported.current.mime="image/heic";check(FolderMovePolicy.move(copy(unsupported.current),target,unsupported.current.name,unsupported,()->true).state.equals("SKIPPED")&&unsupported.updates==0,"unverified container skipped");
        System.out.println("PASS: "+count+" folder policy / actual temporary-file move checks");
    }
}
