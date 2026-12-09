package vn.goalazo.service.discipline;
import java.math.BigDecimal;
import static vn.goalazo.service.results.ResultRules.require;
public final class DisciplineRules {
    private DisciplineRules(){}
    public static void card(String type,int minute,String lineup){
        require(minute>=0&&minute<=180,"Phút thi đấu không hợp lệ.");
        require("yellow".equals(type)||"red".equals(type),"Loại thẻ không hợp lệ.");
        require("on_field".equals(lineup)||"bench".equals(lineup),"Cầu thủ không được nhận sự kiện này.");
    }
    public static void substitution(long out,long in,String outState,String inState,int minute){
        require(out>0&&in>0&&out!=in,"Chọn hai cầu thủ khác nhau.");
        require(minute>=0&&minute<=180,"Phút thi đấu không hợp lệ.");
        require("on_field".equals(outState)&&"bench".equals(inState),"Cầu thủ ra/vào không đúng trạng thái đội hình.");
    }
    public static int due(int yellow,int red,int yellowLimit,int previousYellowCycles,int yellowBan,int redBan){
        require(yellow>=0&&red>=0&&yellowLimit>0&&previousYellowCycles>=0&&yellowBan>=0&&redBan>=0,"Quy tắc kỷ luật không hợp lệ.");
        return Math.max(0,yellow/yellowLimit-previousYellowCycles)*yellowBan+red*redBan;
    }
    public static void sanction(int ban,BigDecimal fine){require(ban>=0&&ban<=255&&fine!=null&&fine.signum()>=0&&fine.scale()<=2&&fine.compareTo(new BigDecimal("9999999999.99"))<=0&&(ban>0||fine.signum()>0),"Mức phạt không hợp lệ.");}
    public static int serve(int ban,int served){require(ban>served&&served>=0,"Án treo giò đã chấp hành hoặc không hợp lệ.");return served+1;}
    public static String appeal(String current,String decision,String explanation){require("pending".equals(current)&&("approved".equals(decision)||"rejected".equals(decision))&&explanation!=null&&!explanation.isBlank()&&explanation.length()<=4000,"Quyết định khiếu nại không hợp lệ.");return decision;}
}
