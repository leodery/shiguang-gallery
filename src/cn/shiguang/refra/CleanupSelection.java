package cn.shiguang.refra;
import java.util.*;
/** Pure batch-selection validation before adding to the existing system-trash flow. */
public final class CleanupSelection {
    public static final class Plan {
        public final LinkedHashSet<Long> ids;public final int protectedCount;public final String error;
        Plan(LinkedHashSet<Long> ids,int skipped,String error){this.ids=ids;this.protectedCount=skipped;this.error=error;}
    }
    public static Plan plan(Collection<Long> existing,Collection<Long> requested,Set<Long> available,Set<Long> protectedIds,List<? extends Collection<Long>> groups,int max){
        LinkedHashSet<Long> result=new LinkedHashSet<>();for(Long id:existing)if(available.contains(id)&&!protectedIds.contains(id))result.add(id);
        int skipped=0;for(Long id:new LinkedHashSet<>(requested)){if(!available.contains(id)||protectedIds.contains(id)){skipped++;continue;}result.add(id);}
        if(result.size()>max)return new Plan(new LinkedHashSet<>(existing),skipped,"每次最多待清理 "+max+" 张，请减少选择或先处理已有待清理照片");
        for(Collection<Long> group:groups)if(!group.isEmpty()&&result.containsAll(group))return new Plan(new LinkedHashSet<>(existing),skipped,"有一组照片被全部选中，请至少留下一张后再加入待清理");
        return new Plan(result,skipped,"");
    }
}
