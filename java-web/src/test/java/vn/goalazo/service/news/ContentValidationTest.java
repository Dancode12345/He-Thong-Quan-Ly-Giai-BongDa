package vn.goalazo.service.news;
import org.junit.jupiter.api.Test;
import vn.goalazo.model.news.News;
import vn.goalazo.model.news.Regulation;
import static org.junit.jupiter.api.Assertions.*;

class ContentValidationTest {
    private News news(){News n=new News();n.setSeasonId(1L);n.setTitle("Khai mạc giải bóng đá");n.setContent("Nội dung");return n;}
    @Test void slugsAreUniqueAndStable(){
        News a=NewsService.validate(news()),b=NewsService.validate(news());
        assertNotEquals(a.getSlug(),b.getSlug());String slug=a.getSlug();a.setTitle("Tiêu đề mới");NewsService.validate(a);assertEquals(slug,a.getSlug());
    }
    @Test void rejectsUnsafeLinksAndMissingSeason(){
        assertThrows(IllegalArgumentException.class,()->ContentAccess.optionalUrl("javascript:alert(1)"));
        assertThrows(IllegalArgumentException.class,()->ContentAccess.optionalUrl("//other.example/image"));
        assertEquals("https://example.org/document.pdf",ContentAccess.optionalUrl("https://example.org/document.pdf"));
        News n=news();n.setSeasonId(null);assertThrows(IllegalArgumentException.class,()->NewsService.validate(n));
    }
    @Test void requiresRegulationContentAndValidVersion(){
        Regulation r=new Regulation();r.setSeasonId(1);r.setTitle("Điều lệ");
        assertThrows(IllegalArgumentException.class,()->RegulationService.validate(r));
        r.setContent("Văn bản");r.setVersion(0);assertThrows(IllegalArgumentException.class,()->RegulationService.validate(r));
        r.setVersion(1);assertDoesNotThrow(()->RegulationService.validate(r));
    }
}
