package vn.goalazo.model.statistics;

public record PlayerStat(long playerId,String playerName,String teamName,long goals,long assists) {
    public long getPlayerId(){return playerId;}
    public String getPlayerName(){return playerName;}
    public String getTeamName(){return teamName;}
    public long getGoals(){return goals;}
    public long getAssists(){return assists;}
}
