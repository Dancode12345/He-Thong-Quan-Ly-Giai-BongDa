package vn.goalazo.security;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;

public final class AttemptLimiter {
    private record Bucket(long until,int count){}
    private final Map<String,Bucket> buckets=new HashMap<>();
    private final Clock clock;
    private long sweep;
    public AttemptLimiter(){this(Clock.systemUTC());}
    public AttemptLimiter(Clock clock){this.clock=clock;}
    public synchronized boolean allow(String identity,String ip){
        long now=clock.millis();
        if(now>=sweep||buckets.size()>=4096){buckets.values().removeIf(v->v.until<=now);sweep=now+60_000;}
        String a="u:"+identity,b="ip:"+ip;
        Bucket u=buckets.get(a),i=buckets.get(b);
        if(u!=null&&u.until<=now){buckets.remove(a);u=null;}
        if(i!=null&&i.until<=now){buckets.remove(b);i=null;}
        if((u!=null&&u.count>=8)||(i!=null&&i.count>=40)||buckets.size()+(u==null?1:0)+(i==null?1:0)>4096)return false;
        buckets.put(a,u==null?new Bucket(now+600_000,1):new Bucket(u.until,u.count+1));
        buckets.put(b,i==null?new Bucket(now+600_000,1):new Bucket(i.until,i.count+1));return true;
    }
}
