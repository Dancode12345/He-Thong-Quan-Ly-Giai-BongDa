package vn.goalazo.service.competitions;

import java.util.*;
import static vn.goalazo.service.competitions.CompetitionRules.*;

/** Validates the same metadata as Do-An-Chuyen-Nganh competition-profile.js. */
public record CompetitionProfile(String type,String customType,int playersPerSide,String ageCategory,Integer ageLimit,
    String audience,String customAudience,String division,int rosterLimit) {
    public static final Map<String,Integer> FIXED=Map.ofEntries(
        Map.entry("football_3",3),Map.entry("football_4",4),Map.entry("football_5",5),Map.entry("football_6",6),
        Map.entry("football_7",7),Map.entry("football_8",8),Map.entry("football_9",9),Map.entry("football_10",10),
        Map.entry("football_11",11),Map.entry("futsal",5),Map.entry("beach",5),Map.entry("blind",5),Map.entry("partially_sighted",5));
    private static final Set<String> FLEX=Set.of("walking","amputee","powerchair","custom");
    private static final Set<String> AGES=Set.of("open","under","over");
    private static final Set<String> AUDIENCES=Set.of("open","tn_hs_sv","youth","primary","secondary","highschool","student","club","company","community","custom");
    private static final Set<String> DIVISIONS=Set.of("open","male","female","mixed");
    private static String param(Map<String,String[]> map,String key){String[] a=map.get(key);return a!=null&&a.length==1?a[0]:null;}
    private static String choice(Map<String,String[]> map,String key,Set<String> valid){
        String value=Objects.toString(param(map,key),"open");
        if(!valid.contains(value))throw new IllegalArgumentException("Điều kiện tham dự không hợp lệ.");
        return value;
    }
    private static String text(String v,String label){
        String s=required(v,80,label);if(s.chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException(label+" không hợp lệ.");return s;
    }
    public static CompetitionProfile parse(Map<String,String[]> map){
        String type=Objects.toString(param(map,"type"),"");
        if(!FIXED.containsKey(type)&&!FLEX.contains(type))throw new IllegalArgumentException("Chọn loại hình bóng đá hợp lệ.");
        int players=number(param(map,"players"),2,11,"Số cầu thủ trên sân");
        if(FIXED.containsKey(type)&&players!=FIXED.get(type))throw new IllegalArgumentException("Số cầu thủ không khớp loại hình đã chọn.");
        String age=choice(map,"ageCategory",AGES),aud=choice(map,"audience",AUDIENCES),div=choice(map,"division",DIVISIONS);
        Integer limit="open".equals(age)?null:number(param(map,"ageLimit"),3,99,"Mốc tuổi");
        int roster=number(param(map,"rosterLimit"),players,32,"Giới hạn cầu thủ đăng ký");
        return new CompetitionProfile(type,"custom".equals(type)?text(param(map,"customType"),"Tên loại hình"):"",players,age,limit,aud,
            "custom".equals(aud)?text(param(map,"customAudience"),"Tên đối tượng"):"",div,roster);
    }
    private static String quote(String v){return "\""+v.replace("\\","\\\\").replace("\"","\\\"")+"\"";}
    public String json(){
        return "{\"type\":"+quote(type)+",\"customType\":"+quote(customType)+",\"playersPerSide\":"+playersPerSide+
            ",\"ageCategory\":"+quote(ageCategory)+",\"ageLimit\":"+ageLimit+",\"audience\":"+quote(audience)+
            ",\"customAudience\":"+quote(customAudience)+",\"division\":"+quote(division)+",\"rosterLimit\":"+rosterLimit+"}";
    }
}
