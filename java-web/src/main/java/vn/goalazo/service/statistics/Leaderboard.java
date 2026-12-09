package vn.goalazo.service.statistics;

import java.util.*;
import java.util.function.ToLongFunction;
import vn.goalazo.model.statistics.PlayerStat;

/** Competition ranking: tied primary totals share rank (1, 1, 3). */
public final class Leaderboard {
    private Leaderboard(){}
    public record Ranked(int rank,PlayerStat player){
        public int getRank(){return rank;}
        public PlayerStat getPlayer(){return player;}
    }
    public static List<Ranked> rank(List<PlayerStat> rows,boolean assists){
        ToLongFunction<PlayerStat> metric=assists?PlayerStat::assists:PlayerStat::goals;
        ToLongFunction<PlayerStat> secondary=assists?PlayerStat::goals:PlayerStat::assists;
        List<PlayerStat> ordered=rows.stream().filter(p->metric.applyAsLong(p)>0)
            .sorted(Comparator.comparingLong(metric).reversed()
                .thenComparing(Comparator.comparingLong(secondary).reversed())
                .thenComparing(PlayerStat::playerName,String.CASE_INSENSITIVE_ORDER)
                .thenComparingLong(PlayerStat::playerId)).toList();
        List<Ranked> ranked=new ArrayList<>();long previous=-1;int rank=0;
        for(int i=0;i<ordered.size();i++){
            PlayerStat p=ordered.get(i);long n=metric.applyAsLong(p);
            if(n!=previous){rank=i+1;previous=n;}ranked.add(new Ranked(rank,p));
        }
        return List.copyOf(ranked);
    }
}
