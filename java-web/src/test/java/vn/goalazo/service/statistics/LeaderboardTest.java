package vn.goalazo.service.statistics;
import java.util.List;
import org.junit.jupiter.api.Test;
import vn.goalazo.model.statistics.PlayerStat;
import static org.junit.jupiter.api.Assertions.*;

class LeaderboardTest {
    @Test void separateRanksAndTies(){
        var rows=List.of(new PlayerStat(1,"A","T1",5,0),new PlayerStat(2,"B","T2",5,2),new PlayerStat(3,"C","T1",2,4),new PlayerStat(4,"D","T2",0,4));
        var scorers=Leaderboard.rank(rows,false);var assists=Leaderboard.rank(rows,true);
        assertEquals(List.of(1,1,3),scorers.stream().map(Leaderboard.Ranked::rank).toList());
        assertEquals(List.of(2L,1L,3L),scorers.stream().map(x->x.player().playerId()).toList());
        assertEquals(List.of(1,1,3),assists.stream().map(Leaderboard.Ranked::rank).toList());
        assertEquals(List.of(3L,4L,2L),assists.stream().map(x->x.player().playerId()).toList());
        assertTrue(Leaderboard.rank(List.of(),true).isEmpty());
    }
}
