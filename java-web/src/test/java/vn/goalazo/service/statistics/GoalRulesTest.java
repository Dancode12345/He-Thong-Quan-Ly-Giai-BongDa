package vn.goalazo.service.statistics;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static vn.goalazo.service.statistics.GoalRules.*;

class GoalRulesTest {
    Player p(long id,long team,String state){return new Player(id,team,true,true,state);}
    @Test void validatesGoalAndAssist(){
        assertDoesNotThrow(()->validate("goal",12,10,1,2,p(10,1,"on_field"),p(11,1,"on_field")));
        assertThrows(IllegalArgumentException.class,()->validate("goal",12,10,1,2,p(10,1,"on_field"),p(10,1,"on_field")));
        assertThrows(IllegalArgumentException.class,()->validate("goal",12,10,1,2,p(10,1,"on_field"),p(12,2,"on_field")));
    }
    @Test void rejectsUnavailablePlayersAndOutOfOrderEvents(){
        assertThrows(IllegalArgumentException.class,()->validate("goal",12,10,1,2,p(10,1,"bench"),null));
        assertThrows(IllegalArgumentException.class,()->validate("goal",9,10,1,2,p(10,1,"on_field"),null));
        assertThrows(IllegalArgumentException.class,()->validate("goal",12,10,1,2,new Player(10,1,false,true,"on_field"),null));
        assertThrows(IllegalArgumentException.class,()->validate("goal",12,10,1,2,p(10,3,"on_field"),null));
        assertThrows(IllegalArgumentException.class,()->minute("181"));
    }
    @Test void ownGoalCreditsOpponentAndNeverAllowsAssist(){
        assertEquals(2L,creditedTeam("own_goal",1,1,2));assertEquals(1L,creditedTeam("own_goal",2,1,2));
        assertEquals(1L,creditedTeam("goal",1,1,2));
        assertThrows(IllegalArgumentException.class,()->validate("own_goal",12,10,1,2,p(10,1,"on_field"),p(11,1,"on_field")));
    }
    @Test void editingRequiresLiveUnlockedMatch(){
        assertTrue(mayEdit("ongoing","live",false,false,false));
        assertFalse(mayEdit("ongoing","live",false,true,false));
        assertFalse(mayEdit("ongoing","live",true,false,false));
        assertFalse(mayEdit("ongoing","finished",false,false,false));
        assertFalse(mayEdit("finished","live",false,false,false));
    }
}
