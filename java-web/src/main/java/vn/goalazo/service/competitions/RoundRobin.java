package vn.goalazo.service.competitions;
import java.util.*;
public final class RoundRobin {
    private RoundRobin(){}
    public record Pair(long home,long away,int round){}
    public static List<Pair> generate(List<Long> ids,boolean twice){
        if(ids.size()<2||ids.size()>64||new HashSet<>(ids).size()!=ids.size())throw new IllegalArgumentException("Cần 2–64 đội khác nhau.");
        List<Long> ring=new ArrayList<>(ids);
        if(ring.size()%2==1)ring.add(null);
        int n=ring.size(), rounds=n-1;
        List<Pair> first=new ArrayList<>();
        for(int r=0;r<rounds;r++){
            for(int i=0;i<n/2;i++){
                Long a=ring.get(i),b=ring.get(n-1-i);
                if(a!=null&&b!=null)first.add(r%2==0?new Pair(a,b,r+1):new Pair(b,a,r+1));
            }
            ring.add(1,ring.remove(n-1));
        }
        List<Pair> all=new ArrayList<>(first);
        if(twice)for(Pair p:first)all.add(new Pair(p.away,p.home,p.round+rounds));
        return List.copyOf(all);
    }
}
