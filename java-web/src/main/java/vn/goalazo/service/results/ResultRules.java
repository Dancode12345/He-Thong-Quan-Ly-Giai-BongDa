package vn.goalazo.service.results;
import vn.goalazo.model.results.MatchResult;
import java.util.Set;

public final class ResultRules {
    private ResultRules() {}
    public static void require(boolean b,String msg){if(!b)throw new IllegalArgumentException(msg);}
    public static boolean knockout(String stage){return stage!=null&&Set.of("quarterfinal","semifinal","final").contains(stage);}
    public static void transition(String from,String to){
        require("upcoming".equals(from)&&"live".equals(to),"Chỉ bắt đầu trận chưa thi đấu.");
    }
    public static MatchResult resolve(long home,long away,String stage,String type,int h,int a,
            Integer ph,Integer pa,Long forfeiting,int forfeitGoals,String reason){
        require(home>0&&away>0&&home!=away,"Hai đội không hợp lệ.");
        require(type!=null&&Set.of("normal","penalty","forfeit").contains(type),"Loại kết quả không hợp lệ.");
        require(h>=0&&h<=99&&a>=0&&a<=99,"Tỷ số phải từ 0 đến 99.");
        reason=reason==null?"":reason.strip();
        require(reason.length()<=1000,"Lý do quá dài.");
        if(type.equals("forfeit")){
            require(forfeiting!=null&&(forfeiting==home||forfeiting==away),"Chọn đội bị xử thua.");
            require(forfeitGoals>=1&&forfeitGoals<=99&&!reason.isBlank(),"Cần tỷ số xử thua và lý do theo điều lệ.");
            return new MatchResult(forfeiting==home?0:forfeitGoals,forfeiting==away?0:forfeitGoals,type,null,null,forfeiting==home?away:home,reason);
        }
        if(type.equals("penalty")){
            require(h==a&&ph!=null&&pa!=null&&ph>=0&&ph<=99&&pa>=0&&pa<=99&&!ph.equals(pa),"Luân lưu cần tỷ số hòa và phân thắng bại.");
            require(knockout(stage),"Phiên bản này chỉ hỗ trợ luân lưu vòng loại trực tiếp.");
            return new MatchResult(h,a,type,ph,pa,ph>pa?home:away,reason);
        }
        require(!knockout(stage)||h!=a,"Trận loại trực tiếp hòa cần luân lưu.");
        Long winner=h>a?Long.valueOf(home):h<a?Long.valueOf(away):null;
        return new MatchResult(h,a,type,null,null,winner,reason);
    }
}
