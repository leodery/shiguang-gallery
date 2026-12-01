package cn.shiguang.refra;
import java.util.*;
public class BatchPeopleTest {
 static int checks;static void ok(boolean b){checks++;if(!b)throw new AssertionError("check "+checks);}
 static LinkedHashSet<Long> set(long... ids){LinkedHashSet<Long> s=new LinkedHashSet<>();for(long id:ids)s.add(id);return s;}
 public static void main(String[] args){Set<Long> available=set(1,2,3,4,5),protectedIds=set(5);List<Collection<Long>> groups=new ArrayList<>();groups.add(set(1,2,3));
 CleanupSelection.Plan p=CleanupSelection.plan(set(),set(1,2,5),available,protectedIds,groups,500);ok(p.error.isEmpty());ok(p.ids.equals(set(1,2)));ok(p.protectedCount==1);
 p=CleanupSelection.plan(set(1),set(2,3),available,protectedIds,groups,500);ok(!p.error.isEmpty());ok(p.ids.equals(set(1)));
 p=CleanupSelection.plan(set(1),set(1,2),available,protectedIds,groups,500);ok(p.ids.equals(set(1,2))&&p.error.isEmpty());
 p=CleanupSelection.plan(set(),set(99,5),available,protectedIds,groups,500);ok(p.ids.isEmpty()&&p.protectedCount==2);
 p=CleanupSelection.plan(set(4),set(1,2),available,protectedIds,groups,2);ok(!p.error.isEmpty()&&p.ids.equals(set(4)));
 p=CleanupSelection.plan(set(4),set(),available,protectedIds,groups,500);ok(p.ids.equals(set(4)));
 p=CleanupSelection.plan(set(99,5),set(4),available,protectedIds,groups,500);ok(p.ids.equals(set(4)));
 Set<Long> many=new LinkedHashSet<>();for(long i=1;i<=501;i++)many.add(i);p=CleanupSelection.plan(set(),many,many,set(),Collections.emptyList(),500);ok(!p.error.isEmpty()&&p.ids.isEmpty());
 many.remove(501L);p=CleanupSelection.plan(set(),many,many,set(),Collections.emptyList(),500);ok(p.error.isEmpty()&&p.ids.size()==500);
 ok(PeopleCategories.matches("人物","人物"));for(String child:PeopleCategories.CHILDREN){ok(PeopleCategories.matches("人物",child));ok(PeopleCategories.matches(child,child));ok(FolderMovePolicy.destination(child).equals("Pictures/拾光分类/"+child+"/"));ok(FolderMovePolicy.restorablePath(FolderMovePolicy.destination(child)));}
 ok(!PeopleCategories.matches("人物/我自己","人物/我的朋友"));ok(!PeopleCategories.belongs("人物/../../非法"));ok(!PeopleCategories.belongs("宠物动物"));ok(!FolderMovePolicy.destination("人物/../../非法").contains("/../"));
 System.out.println("PASS: "+checks+" batch cleanup, group retention, limits, people hierarchy and destination checks");}
}
