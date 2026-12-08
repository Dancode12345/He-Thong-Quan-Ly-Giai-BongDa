
package vn.goalazo.service.reports;

import vn.goalazo.dao.reports.ReportDao;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Element;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

public final class ReportExportService {

    private ReportExportService() {
    }

    public static byte[] exportExcel(
            ReportDao.Summary summary,
            List<ReportDao.MatchRow> matches,
            List<ReportDao.PlayerRow> players)
            throws IOException {

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            createSummarySheet(workbook, summary);
            createMatchSheet(workbook, matches);
            createPlayerSheet(workbook, players);

            workbook.write(output);
            return output.toByteArray();
        }
    }

    private static void createSummarySheet(
            Workbook workbook,
            ReportDao.Summary summary) {

        Sheet sheet = workbook.createSheet("Tong quan");

        String[][] data = {
            {"BÁO CÁO TỔNG QUAN MÙA GIẢI", ""},
            {"Mùa giải", summary.seasonName()},
            {"Tổng số đội đã duyệt", String.valueOf(summary.totalTeams())},
            {"Tổng số trận (không tính trận đã hủy)",
                    String.valueOf(summary.totalMatches())},
            {"Số trận đã kết thúc",
                    String.valueOf(summary.finishedMatches())}
        };

        for (int i = 0; i < data.length; i++) {
            Row row = sheet.createRow(i);
            for (int j = 0; j < data[i].length; j++) {
                row.createCell(j).setCellValue(data[i][j]);
            }
        }

        sheet.setColumnWidth(0, 9000);
        sheet.setColumnWidth(1, 10000);
    }

    private static void createMatchSheet(
            Workbook workbook,
            List<ReportDao.MatchRow> matches) {

        Sheet sheet = workbook.createSheet("Ket qua thi dau");

        String[] headers = {
            "Ngày thi đấu", "Đội nhà", "Bàn thắng",
            "Bàn thua", "Đội khách", "Giai đoạn", "Loại kết quả"
        };

        Row header = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            header.createCell(i).setCellValue(headers[i]);
        }

        int index = 1;

        for (ReportDao.MatchRow match : matches) {
            Row row = sheet.createRow(index++);

            row.createCell(0).setCellValue(
                    value(match.date()));
            row.createCell(1).setCellValue(
                    value(match.homeTeam()));
            row.createCell(2).setCellValue(match.homeScore());
            row.createCell(3).setCellValue(match.awayScore());
            row.createCell(4).setCellValue(
                    value(match.awayTeam()));
            row.createCell(5).setCellValue(
                    value(match.stage()));
            row.createCell(6).setCellValue(
                    value(match.resultType()));
        }

        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private static void createPlayerSheet(
            Workbook workbook,
            List<ReportDao.PlayerRow> players) {

        Sheet sheet = workbook.createSheet("Thong ke cau thu");

        String[] headers = {
            "Cầu thủ", "Đội bóng", "Bàn thắng", "Kiến tạo"
        };

        Row header = sheet.createRow(0);

        for (int i = 0; i < headers.length; i++) {
            header.createCell(i).setCellValue(headers[i]);
        }

        int index = 1;

        for (ReportDao.PlayerRow player : players) {
            Row row = sheet.createRow(index++);

            row.createCell(0).setCellValue(
                    value(player.playerName()));
            row.createCell(1).setCellValue(
                    value(player.teamName()));
            row.createCell(2).setCellValue(player.goals());
            row.createCell(3).setCellValue(player.assists());
        }

        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    public static byte[] exportPdf(
            ReportDao.Summary summary,
            List<ReportDao.MatchRow> matches,
            List<ReportDao.PlayerRow> players,
            byte[] fontBytes)
            throws IOException, DocumentException {

        ByteArrayOutputStream output = new ByteArrayOutputStream();

        BaseFont baseFont = BaseFont.createFont(
                "arial.ttf",
                BaseFont.IDENTITY_H,
                BaseFont.EMBEDDED,
                false, fontBytes, null);

        Font titleFont = new Font(baseFont, 18, Font.BOLD);
        Font headingFont = new Font(baseFont, 13, Font.BOLD);
        Font normalFont = new Font(baseFont, 10, Font.NORMAL);
        Font headerFont = new Font(baseFont, 9, Font.BOLD);

        Document document = new Document(PageSize.A4.rotate(), 30, 30, 30, 30);

        PdfWriter.getInstance(document, output);
        document.open();

        Paragraph title = new Paragraph(
                "BÁO CÁO TỔNG HỢP MÙA GIẢI",
                titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        document.add(title);

        document.add(new Paragraph(
                "Mùa giải: " + summary.seasonName(),
                normalFont));

        document.add(new Paragraph(
                "Tổng số đội đã duyệt: " + summary.totalTeams(),
                normalFont));

        document.add(new Paragraph(
                "Tổng số trận: " + summary.totalMatches(),
                normalFont));

        document.add(new Paragraph(
                "Số trận đã kết thúc: " + summary.finishedMatches(),
                normalFont));

        document.add(new Paragraph(" "));
        document.add(new Paragraph(
                "I. KẾT QUẢ THI ĐẤU",
                headingFont));

        PdfPTable matchTable = new PdfPTable(
                new float[]{1.2f, 2.5f, 1f, 1f, 2.5f, 1.5f, 1.5f});
        matchTable.setWidthPercentage(100);

        addHeaders(matchTable, headerFont,
                "Ngày", "Đội nhà", "Bàn thắng",
                "Bàn thua", "Đội khách", "Giai đoạn", "Loại kết quả");

        for (ReportDao.MatchRow match : matches) {
            addCell(matchTable, normalFont, value(match.date()));
            addCell(matchTable, normalFont, value(match.homeTeam()));
            addCell(matchTable, normalFont,
                    String.valueOf(match.homeScore()));
            addCell(matchTable, normalFont,
                    String.valueOf(match.awayScore()));
            addCell(matchTable, normalFont, value(match.awayTeam()));
            addCell(matchTable, normalFont, value(match.stage()));
            addCell(matchTable, normalFont, value(match.resultType()));
        }

        matchTable.setHeaderRows(1);
        document.add(matchTable);
        document.add(new Paragraph(" "));

        document.add(new Paragraph(
                "II. THỐNG KÊ CẦU THỦ",
                headingFont));

        PdfPTable playerTable = new PdfPTable(
                new float[]{3f, 3f, 1.2f, 1.2f});
        playerTable.setWidthPercentage(100);

        addHeaders(playerTable, headerFont,
                "Cầu thủ", "Đội bóng", "Bàn thắng", "Kiến tạo");

        for (ReportDao.PlayerRow player : players) {
            addCell(playerTable, normalFont,
                    value(player.playerName()));
            addCell(playerTable, normalFont,
                    value(player.teamName()));
            addCell(playerTable, normalFont,
                    String.valueOf(player.goals()));
            addCell(playerTable, normalFont,
                    String.valueOf(player.assists()));
        }

        playerTable.setHeaderRows(1);
        document.add(playerTable);
        document.close();

        return output.toByteArray();
    }

    private static void addHeaders(
            PdfPTable table,
            Font font,
            String... headers) {

        for (String text : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(text, font));
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell.setPadding(6);
            table.addCell(cell);
        }
    }

    private static void addCell(
            PdfPTable table,
            Font font,
            String text) {

        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(5);
        table.addCell(cell);
    }

    private static String value(String text) {
        return text == null ? "" : text;
    }
}
