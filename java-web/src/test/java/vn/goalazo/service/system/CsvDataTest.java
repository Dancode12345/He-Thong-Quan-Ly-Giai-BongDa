package vn.goalazo.service.system;
import org.junit.jupiter.api.Test;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
final class CsvDataTest {
 @Test void quotedVietnamese()throws Exception{var input=new ByteArrayInputStream("\uFEFFname,description\r\n\"Giải bóng đá\",\"a,b\"\r\n".getBytes(StandardCharsets.UTF_8));assertEquals(List.of(List.of("Giải bóng đá","a,b")),CsvData.parse(input,List.of("name","description")));}
 @Test void badHeader(){assertThrows(IllegalArgumentException.class,()->CsvData.parse(new ByteArrayInputStream("wrong\nx".getBytes(StandardCharsets.UTF_8)),List.of("name")));}
 @Test void spreadsheetSafety(){assertEquals("\"'=1+1\"\r\n",CsvData.line(List.of("=1+1")));}
}
