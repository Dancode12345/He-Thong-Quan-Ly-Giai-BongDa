package vn.goalazo.results;
import vn.goalazo.service.results.*;
import vn.goalazo.service.discipline.DisciplineRules;
import vn.goalazo.security.Viewer;
import java.util.*;
import java.math.BigDecimal;

/** Runs with JDK alone (no JDBC, servlet container or JUnit necessary). */
public final class OfflineModuleChecks {
    private static int checks;
    private static void check(boolean b,String name){if(!b)throw new AssertionError(name);checks++;}
    private static void rejects(Runnable f,String name){try{f.run();throw new AssertionError(name);}catch(IllegalArgumentException|SecurityException expected){checks++;}}
    public static int run(){
        checks=0;
        check(ResultRules.resolve(1,2,"group","normal",3,1,null,null,null,0,"").winner()==1,"home win");
        check(ResultRules.resolve(1,2,"group","normal",0,2,null,null,null,0,"").winner()==2,"away win");
        check(ResultRules.resolve(1,2,"group","normal",1,1,null,null,null,0,"").winner()==null,"draw");
        rejects(()->ResultRules.resolve(1,2,"group","normal",-1,0,null,null,null,0,""),"negative");
        rejects(()->ResultRules.resolve(1,2,"final","normal",1,1,null,null,null,0,""),"knockout draw");
        check(ResultRules.resolve(1,2,"final","penalty",1,1,3,5,null,0,"").winner()==2,"penalty");
        rejects(()->ResultRules.resolve(1,2,"final","penalty",1,1,4,4,null,0,""),"penalty tie");
        rejects(()->ResultRules.resolve(1,2,"final","penalty",2,1,4,3,null,0,""),"non-draw penalty");
        rejects(()->ResultRules.resolve(1,2,"group","penalty",1,1,4,3,null,0,""),"group penalty unsupported");
        var f=ResultRules.resolve(1,2,"group","forfeit",0,0,null,null,2L,3,"Theo điều lệ");check(f.winner()==1&&f.home()==3&&f.away()==0,"forfeit");
        rejects(()->ResultRules.resolve(1,2,"group","forfeit",0,0,null,null,3L,3,"invalid"),"outsider");
        rejects(()->ResultRules.resolve(1,2,"group","forfeit",0,0,null,null,1L,3,""),"no reason");
        rejects(()->ResultRules.resolve(1,2,"group",null,0,0,null,null,null,0,""),"missing type");
        ResultRules.transition("upcoming","live");checks++;
        rejects(()->ResultRules.transition("finished","live"),"illegal transition");
        var teams=List.of(new StandingRules.Team(1,"A",10,"A"),new StandingRules.Team(2,"B",10,"A"),new StandingRules.Team(3,"C",10,"A"),new StandingRules.Team(4,"D",20,"B"),new StandingRules.Team(5,"E",20,"B"));
        var games=List.of(new StandingRules.Game(1,2,1,0,"group",true),new StandingRules.Game(2,3,4,0,"group",true),new StandingRules.Game(1,3,0,1,"group",true),new StandingRules.Game(2,1,99,0,"final",true),new StandingRules.Game(1,3,99,0,"group",false),new StandingRules.Game(4,5,2,2,"group",true));
        var p=new StandingRules.Points(3,1,0,List.of("points","goal_difference","goals_for"));var table=StandingRules.calculate(teams,games,p);
        check(table.get(0).team().id()==2&&table.get(0).points()==3,"goal difference");check(table.get(0).played()==2&&table.get(0).gd()==3,"exclude knockout/unapproved");
        check(table.get(3).rank()==1&&table.get(4).rank()==1&&table.get(3).points()==1,"separate group, shared rank");
        var head=StandingRules.calculate(List.of(teams.get(0),teams.get(1),teams.get(2)),List.of(new StandingRules.Game(1,2,1,0,"group",true),new StandingRules.Game(2,3,5,0,"group",true),new StandingRules.Game(1,3,1,1,"group",true),new StandingRules.Game(2,3,1,1,"group",true)),new StandingRules.Points(3,1,0,List.of("points","head_to_head","goal_difference","goals_for")));
        check(head.get(0).team().id()==1&&head.get(0).points()==4,"head to head before GD");
        var alternate=StandingRules.calculate(teams,games,new StandingRules.Points(5,2,1,List.of("points","goals_for")));check(alternate.get(0).points()==6,"configurable points");
        rejects(()->new StandingRules.Points(0,1,3,List.of("points")),"bad config");
        DisciplineRules.card("yellow",15,"on_field");checks++;
        rejects(()->DisciplineRules.card("red",45,"sent_off"),"already sent off");
        rejects(()->DisciplineRules.card(null,20,"bench"),"missing card type");
        DisciplineRules.substitution(1,2,"on_field","bench",45);checks++;
        rejects(()->DisciplineRules.substitution(1,1,"on_field","bench",45),"same player");
        rejects(()->DisciplineRules.substitution(1,2,"bench","on_field",45),"invalid lineup");
        check(DisciplineRules.due(5,1,2,1,1,2)==3,"card threshold preview");
        rejects(()->DisciplineRules.due(1,1,0,0,1,1),"invalid threshold");
        DisciplineRules.sanction(1,new BigDecimal("200000"));checks++;
        rejects(()->DisciplineRules.sanction(0,BigDecimal.ZERO),"empty penalty");
        rejects(()->DisciplineRules.sanction(1,new BigDecimal("-1")),"negative fine");
        check(DisciplineRules.serve(2,1)==2,"complete ban");rejects(()->DisciplineRules.serve(2,2),"served twice");
        check(DisciplineRules.appeal("pending","approved","Lý do").equals("approved"),"appeal approved");
        rejects(()->DisciplineRules.appeal("approved","rejected","retry"),"appeal already decided");
        rejects(()->DisciplineRules.appeal("pending","approved",""),"missing explanation");
        var ref=new Viewer(7,"ref","Ref","stamp",List.of(new Viewer.Grant(1,"referee",3L,4L)));
        check(ref.allows(3,4L,Set.of("referee")),"role in scope");check(!ref.allows(3,5L,Set.of("referee")),"wrong season");check(!ref.allows(3,4L,Set.of("admin")),"ref not admin");
        return checks;
    }
    public static void main(String[] args){System.out.println("PASS: "+run()+" offline checks");}
}
