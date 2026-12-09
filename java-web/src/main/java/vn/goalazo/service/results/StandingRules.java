package vn.goalazo.service.results;
import java.util.*;
import static vn.goalazo.service.results.ResultRules.require;

/** Computes standings from approved group/round-robin results, never incrementally. */
public final class StandingRules {
    private StandingRules(){}
    public record Team(long id,String name,long group,String groupName){}
    public record Game(long home,long away,int h,int a,String stage,boolean approved){}
    public record Points(int win,int draw,int loss,List<String> order){
        public Points{require(win>draw&&draw>=loss&&loss>=0,"Quy tắc điểm không hợp lệ.");order=List.copyOf(order);require(!order.isEmpty()&&order.get(0).equals("points")&&new HashSet<>(order).size()==order.size()&&Set.of("points","head_to_head","goal_difference","goals_for").containsAll(order),"Tiêu chí xếp hạng không hỗ trợ.");}
    }
    public record Row(int rank,Team team,int played,int win,int draw,int loss,int gf,int ga,int gd,int points){}
    private static final class Totals {int w,d,l,gf,ga;int pts(Points p){return w*p.win+d*p.draw+l*p.loss;}int gd(){return gf-ga;}void add(int a,int b){gf+=a;ga+=b;if(a>b)w++;else if(a==b)d++;else l++;}}
    public static List<Row> calculate(List<Team> teams,List<Game> games,Points points){
        Map<Long,List<Team>> groups=new TreeMap<>();Map<Long,Team> byId=new HashMap<>();
        for(Team t:teams){require(byId.put(t.id,t)==null,"Đội bị trùng.");groups.computeIfAbsent(t.group,k->new ArrayList<>()).add(t);}
        List<Row> result=new ArrayList<>();
        for(var group:groups.values()){
            Map<Long,Totals> all=new HashMap<>();for(Team t:group)all.put(t.id,new Totals());
            List<Game> valid=new ArrayList<>();
            for(Game g:games){if(!g.approved||!Set.of("group","roundrobin").contains(g.stage)||!all.containsKey(g.home)||!all.containsKey(g.away))continue;require(g.home!=g.away&&g.h>=0&&g.a>=0,"Trận không hợp lệ.");valid.add(g);all.get(g.home).add(g.h,g.a);all.get(g.away).add(g.a,g.h);}
            Map<Integer,List<Team>> buckets=new TreeMap<>(Comparator.reverseOrder());for(Team t:group)buckets.computeIfAbsent(all.get(t.id).pts(points),k->new ArrayList<>()).add(t);
            int rank=0;for(var bucket:buckets.values()){
                Map<Long,Totals> mini=new HashMap<>();for(Team t:bucket)mini.put(t.id,new Totals());
                for(Game g:valid)if(mini.containsKey(g.home)&&mini.containsKey(g.away)){mini.get(g.home).add(g.h,g.a);mini.get(g.away).add(g.a,g.h);}
                Comparator<Team> cmp=(x,y)->0;
                for(String key:points.order){Comparator<Team> next=switch(key){case "head_to_head"->Comparator.comparingInt((Team t)->mini.get(t.id).pts(points)).thenComparingInt(t->mini.get(t.id).gd()).thenComparingInt(t->mini.get(t.id).gf);case "goal_difference"->Comparator.comparingInt(t->all.get(t.id).gd());case "goals_for"->Comparator.comparingInt(t->all.get(t.id).gf);default->Comparator.comparingInt(t->all.get(t.id).pts(points));};cmp=cmp.thenComparing(next.reversed());}
                // Equal sporting criteria share rank; ID only provides deterministic display order.
                bucket.sort(cmp.thenComparingLong(Team::id));Team previous=null;int shared=0;
                for(Team t:bucket){rank++;if(previous==null||cmp.compare(previous,t)!=0)shared=rank;Totals z=all.get(t.id);result.add(new Row(shared,t,z.w+z.d+z.l,z.w,z.d,z.l,z.gf,z.ga,z.gd(),z.pts(points)));previous=t;}
            }
        }
        return List.copyOf(result);
    }
}
