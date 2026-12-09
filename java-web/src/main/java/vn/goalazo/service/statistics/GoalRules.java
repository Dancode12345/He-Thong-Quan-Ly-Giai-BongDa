package vn.goalazo.service.statistics;

import java.util.Set;

/** Pure rules shared by request validation, persistence and tests. */
public final class GoalRules {
    private static final Set<String> TYPES=Set.of("goal","own_goal");
    private GoalRules(){}
    public record Player(long id,long team,boolean approved,boolean eligible,String state){}
    public static void require(boolean ok,String message){if(!ok)throw new IllegalArgumentException(message);}
    public static long id(String raw){
        try{long id=Long.parseLong(raw);if(id>0)return id;}catch(NumberFormatException ignored){}
        throw new IllegalArgumentException("Mã định danh không hợp lệ.");
    }
    public static int minute(String raw){
        try{int n=Integer.parseInt(raw);if(n>=0&&n<=180)return n;}catch(NumberFormatException ignored){}
        throw new IllegalArgumentException("Phút thi đấu phải từ 0 đến 180.");
    }
    public static boolean isGoal(String type){return type!=null&&TYPES.contains(type);}
    public static boolean mayEdit(String season,String match,boolean reportLocked,boolean submitted,boolean approved){
        return "ongoing".equals(season)&&"live".equals(match)&&!reportLocked&&!submitted&&!approved;
    }
    public static void validate(String type,int minute,int lastMinute,long home,long away,Player player,Player assist){
        require(isGoal(type),"Loại sự kiện không hợp lệ.");
        require(minute>=0&&minute<=180&&minute>=lastMinute,"Phút thi đấu không hợp lệ hoặc trước diễn biến đã ghi.");
        require(home>0&&away>0&&home!=away,"Trận chưa đủ hai đội.");
        require(player!=null&&player.id()>0&&(player.team()==home||player.team()==away)&&available(player),"Cầu thủ phải thuộc đội hình đã duyệt và đang trên sân.");
        if("own_goal".equals(type))require(assist==null,"Bàn phản lưới không ghi kiến tạo.");
        if(assist!=null)require(assist.id()>0&&assist.id()!=player.id()&&assist.team()==player.team()&&available(assist),"Kiến tạo phải là cầu thủ khác, cùng đội và đang trên sân.");
    }
    private static boolean available(Player p){return p.approved()&&p.eligible()&&"on_field".equals(p.state());}
    public static long creditedTeam(String type,long team,long home,long away){
        require(isGoal(type)&&home>0&&away>0&&home!=away&&(team==home||team==away),"Đội hoặc sự kiện không hợp lệ.");
        return "own_goal".equals(type)?(team==home?away:home):team;
    }
}
