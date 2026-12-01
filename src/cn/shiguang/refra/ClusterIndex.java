package cn.shiguang.refra;

import java.util.*;
/** All matching edges are included; union-find returns each connected candidate set once. */
public final class ClusterIndex {
    public static final class Descriptor {
        public final long hash;public final float aspect;public final int[] rgb,gray;
        public Descriptor(long hash,float aspect,int[] rgb,int[] gray){this.hash=hash;this.aspect=aspect;this.rgb=rgb;this.gray=gray;}
    }
    private static final class Node {long hash;ArrayList<Integer> ids=new ArrayList<>();TreeMap<Integer,Node> children=new TreeMap<>();Node(long h,int id){hash=h;ids.add(id);}}
    public interface LinkPolicy {boolean allow(int left,int right);}
    private final LinkPolicy policy;private final boolean deferred;private final ArrayList<ArrayList<Integer>> members=new ArrayList<>();
    private Node root;private final ArrayList<Descriptor> entries=new ArrayList<>();private final ArrayList<Integer> parents=new ArrayList<>(),sizes=new ArrayList<>();private final int radius;
    public ClusterIndex(int radius){this(radius,null);}
    public ClusterIndex(int radius,LinkPolicy policy){this(radius,policy,false);}
    public ClusterIndex(int radius,LinkPolicy policy,boolean deferred){this.radius=radius;this.policy=policy;this.deferred=deferred;}
    int find(int i){while(parents.get(i)!=i){parents.set(i,parents.get(parents.get(i)));i=parents.get(i);}return i;}
    public boolean link(int a,int b){a=find(a);b=find(b);if(a==b)return true;if(policy!=null)for(int x:members.get(a))for(int y:members.get(b))if(!policy.allow(x,y))return false;if(sizes.get(a)<sizes.get(b)){int t=a;a=b;b=t;}parents.set(b,a);sizes.set(a,sizes.get(a)+sizes.get(b));members.get(a).addAll(members.get(b));members.get(b).clear();return true;}
    void union(int a,int b){link(a,b);}
    public int add(Descriptor d){int id=entries.size();entries.add(d);parents.add(id);sizes.add(1);members.add(new ArrayList<>(Collections.singletonList(id)));if(d==null)return id;if(root==null){root=new Node(d.hash,id);return id;}
        ArrayDeque<Node> stack=new ArrayDeque<>();if(!deferred)stack.push(root);while(!stack.isEmpty()){Node n=stack.pop();int dist=Long.bitCount(n.hash^d.hash);if(dist<=radius)for(int other:n.ids){Descriptor p=entries.get(other);if(!deferred&&Similarity.match(p.hash,d.hash,p.aspect,d.aspect,p.rgb,d.rgb,p.gray,d.gray,radius))union(id,other);}
            for(Node child:n.children.subMap(Math.max(0,dist-radius),true,Math.min(64,dist+radius),true).values())stack.push(child);}
        Node current=root;while(true){int distance=Long.bitCount(current.hash^d.hash);if(distance==0){current.ids.add(id);break;}Node next=current.children.get(distance);if(next==null){current.children.put(distance,new Node(d.hash,id));break;}current=next;}return id;
    }

    public void connectCandidates(){if(!deferred||root==null)return;for(int id=0;id<entries.size();id++){Descriptor d=entries.get(id);if(d==null)continue;ArrayDeque<Node> stack=new ArrayDeque<>();stack.push(root);while(!stack.isEmpty()){Node n=stack.pop();int dist=Long.bitCount(n.hash^d.hash);if(dist<=radius)for(int other:n.ids){if(other>=id)continue;Descriptor p=entries.get(other);if(Similarity.match(p.hash,d.hash,p.aspect,d.aspect,p.rgb,d.rgb,p.gray,d.gray,radius))union(id,other);}for(Node child:n.children.subMap(Math.max(0,dist-radius),true,Math.min(64,dist+radius),true).values())stack.push(child);}}}
    public ArrayList<ArrayList<Integer>> groups(){LinkedHashMap<Integer,ArrayList<Integer>> map=new LinkedHashMap<>();for(int i=0;i<entries.size();i++)map.computeIfAbsent(find(i),k->new ArrayList<>()).add(i);ArrayList<ArrayList<Integer>> result=new ArrayList<>();for(ArrayList<Integer> group:map.values())if(group.size()>1)result.add(group);return result;}
}
