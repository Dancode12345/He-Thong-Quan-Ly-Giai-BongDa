package vn.goalazo.service.competitions;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Set;

public final class CompetitionRules {
    public static final Set<String> FORMATS=Set.of("roundrobin","groups","knockout","double_roundrobin");
    public static final Set<String> STATUSES=Set.of("draft","scheduled","ongoing","finished","cancelled");
    private static final Map<String,String> TIEBREAKS=Map.of(
        "standard","[\"points\",\"goal_difference\",\"goals_for\"]",
        "goals","[\"points\",\"goals_for\",\"goal_difference\"]",
        "head_to_head","[\"points\",\"head_to_head\",\"goal_difference\",\"goals_for\"]");
    private CompetitionRules(){}
    public static String required(String raw,int max,String field){
        if(raw==null||raw.isBlank()||raw.strip().length()>max)throw new IllegalArgumentException(field+" không hợp lệ.");
        return raw.strip();
    }
    public static String optional(String raw,int max,String field){return raw==null||raw.isBlank()?null:required(raw,max,field);}
    public static long id(String raw){
        try{long n=Long.parseLong(raw);if(n>0)return n;}catch(NumberFormatException ignored){}
        throw new IllegalArgumentException("Mã bản ghi không hợp lệ.");
    }
    public static int number(String raw,int min,int max,String field){
        try{int n=Integer.parseInt(raw);if(n>=min&&n<=max)return n;}catch(NumberFormatException ignored){}
        throw new IllegalArgumentException(field+" phải nằm trong khoảng "+min+"–"+max+".");
    }
    public record SeasonConfig(String name,LocalDate start,LocalDate end,String format,int players,int win,int draw,int loss,String tiebreak){}
    public static SeasonConfig season(String name,String start,String end,String format,String players,String win,String draw,String loss,String rule){
        LocalDate from,to;
        try{from=LocalDate.parse(required(start,10,"Ngày bắt đầu"));to=end==null||end.isBlank()?null:LocalDate.parse(end);}
        catch(DateTimeParseException e){throw new IllegalArgumentException("Ngày không hợp lệ.");}
        if(from.getYear()<1900||from.getYear()>2100||(to!=null&&(to.isBefore(from)||to.getYear()>2100)))throw new IllegalArgumentException("Khoảng ngày mùa giải không hợp lệ.");
        if(format==null||!FORMATS.contains(format))throw new IllegalArgumentException("Thể thức không được hỗ trợ.");
        int side=number(players,1,11,"Số cầu thủ"),w=number(win,0,255,"Điểm thắng"),d=number(draw,0,255,"Điểm hòa"),l=number(loss,0,255,"Điểm thua");
        if(w<=d||d<l)throw new IllegalArgumentException("Điểm thắng phải lớn hơn hòa và điểm hòa không nhỏ hơn thua.");
        if(rule==null||!TIEBREAKS.containsKey(rule))throw new IllegalArgumentException("Tiêu chí bằng điểm không hợp lệ.");
        return new SeasonConfig(required(name,120,"Tên mùa giải"),from,to,format,side,w,d,l,TIEBREAKS.get(rule));
    }
    public static String ruleKey(String json){return TIEBREAKS.entrySet().stream().filter(e->e.getValue().equals(json)).map(Map.Entry::getKey).findFirst().orElse("custom");}
    public static String hours(String from,String to){
        if((from==null||from.isBlank())&&(to==null||to.isBlank()))return null;
        try{if(from==null||to==null||!from.matches("\\d{2}:\\d{2}")||!to.matches("\\d{2}:\\d{2}")||!LocalTime.parse(from).isBefore(LocalTime.parse(to)))throw new IllegalArgumentException();
            return "{\"daily\":{\"start\":\""+from+"\",\"end\":\""+to+"\"}}";
        }catch(IllegalArgumentException|DateTimeParseException e){throw new IllegalArgumentException("Giờ mở cửa và đóng cửa phải hợp lệ trong cùng ngày.");}
    }
    public static boolean transition(String old,String next,long total,long unfinished,long finished){
        if(old==null||next==null||!STATUSES.contains(next))return false;
        return switch(old){
            case "draft" -> "scheduled".equals(next)||("cancelled".equals(next)&&total==0);
            case "scheduled" -> "ongoing".equals(next)||("cancelled".equals(next)&&total==0);
            case "ongoing" -> "finished".equals(next)&&finished>0&&unfinished==0;
            default -> false;
        };
    }
}
