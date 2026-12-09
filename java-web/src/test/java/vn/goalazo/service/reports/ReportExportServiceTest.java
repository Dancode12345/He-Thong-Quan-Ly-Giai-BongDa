package vn.goalazo.service.reports;
import org.junit.jupiter.api.Test;
import vn.goalazo.dao.reports.ReportDao;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.ByteArrayInputStream;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ReportExportServiceTest {
    @Test void exportsValidWorkbookWithVietnameseAndNumericScore()throws Exception{
        byte[] bytes=ReportExportService.exportExcel(new ReportDao.Summary("Giải thử nghiệm",2,1,1),
            List.of(new ReportDao.MatchRow("08/12/2026","Đội A",2,1,"Đội B","final","normal")),
            List.of(new ReportDao.PlayerRow("Nguyễn Văn A","Đội A",2,0)));
        try(var w=new XSSFWorkbook(new ByteArrayInputStream(bytes))){
            assertEquals(3,w.getNumberOfSheets());
            assertEquals("Giải thử nghiệm",w.getSheetAt(0).getRow(1).getCell(1).getStringCellValue());
            assertEquals(2.0,w.getSheetAt(1).getRow(1).getCell(2).getNumericCellValue());
        }
    }
}
