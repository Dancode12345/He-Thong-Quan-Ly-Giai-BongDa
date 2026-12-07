package vn.goalazo.service.competitions;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
final class RoundRobinTest{
 @Test void evenAndOdd(){for(int n=2;n<=9;n++){var ids=new ArrayList<Long>();for(long i=1;i<=n;i++)ids.add(i);var pairs=RoundRobin.generate(ids,false);assertEquals(n*(n-1)/2,pairs.size());var seen=new HashSet<String>();var rounds=new HashSet<String>();for(var p:pairs){assertTrue(seen.add(Math.min(p.home(),p.away())+":"+Math.max(p.home(),p.away())));assertTrue(rounds.add(p.round()+":"+p.home()));assertTrue(rounds.add(p.round()+":"+p.away()));}assertEquals(n*(n-1),RoundRobin.generate(ids,true).size());}}
 @Test void duplicates(){assertThrows(IllegalArgumentException.class,()->RoundRobin.generate(List.of(1L,1L),false));}
}
