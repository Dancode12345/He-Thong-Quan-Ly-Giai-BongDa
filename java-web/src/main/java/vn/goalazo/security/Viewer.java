package vn.goalazo.security;

import java.util.List;
import java.util.Set;

public record Viewer(long id,String username,String fullName,String stamp,List<Grant> grants) {
    public Viewer{grants=List.copyOf(grants);}
    public record Grant(long id,String role,Long competition,Long season) {
        public String getRole(){return role;}
        public Long getCompetition(){return competition;}
        public Long getSeason(){return season;}
    }
    public long getId(){return id;}
    public String getUsername(){return username;}
    public String getFullName(){return fullName;}
    public List<Grant> getGrants(){return grants;}
    public boolean isSuperAdmin(){return grants.stream().anyMatch(g->"super_admin".equals(g.role())&&g.competition()==null&&g.season()==null);}
    public boolean isOrganizer(){return isSuperAdmin()||grants.stream().anyMatch(g->"admin".equals(g.role())||"secretary".equals(g.role()));}
    public boolean allows(long competition,Long season,Set<String> allowed){
        if(competition<=0||allowed.isEmpty())return false;
        if(isSuperAdmin())return true;
        return grants.stream().anyMatch(g->allowed.contains(g.role())&&g.competition()!=null&&g.competition()==competition
            &&(g.season()==null||(season!=null&&g.season().equals(season))));
    }
}
