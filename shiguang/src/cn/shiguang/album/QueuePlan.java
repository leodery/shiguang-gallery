package cn.shiguang.album;

import java.util.*;
/** Durable state is supplied by the controller; uncertain paid requests never silently repeat. */
public final class QueuePlan {
    public final LinkedHashSet<String> pending=new LinkedHashSet<>(),uncertain=new LinkedHashSet<>();
    public String inFlight="";public int completed=0,total=0;public String signature="";
    public void start(Collection<String> ids,String signature){if(!pending.isEmpty()||!inFlight.isEmpty())throw new IllegalStateException("Queue already exists");this.signature=signature;pending.addAll(ids);pending.removeAll(uncertain);total=pending.size();completed=0;}
    public void recover(){if(!inFlight.isEmpty()){pending.remove(inFlight);uncertain.add(inFlight);inFlight="";}}
    public void begin(String id){if(!pending.contains(id)||!inFlight.isEmpty()||uncertain.contains(id))throw new IllegalStateException("Invalid queue transition");inFlight=id;}
    public void finish(String id){if(!id.equals(inFlight))throw new IllegalStateException("Invalid result");pending.remove(id);inFlight="";completed++;}
    public void skipCached(String id){if(pending.remove(id))completed++;if(id.equals(inFlight))inFlight="";uncertain.remove(id);}
    public void uncertain(){if(!inFlight.isEmpty()){pending.remove(inFlight);uncertain.add(inFlight);inFlight="";}}
    public void retryUncertain(){if(!inFlight.isEmpty())throw new IllegalStateException("Request active");pending.addAll(uncertain);uncertain.clear();}
    public void discard(){pending.clear();inFlight="";total=completed=0;}
}
