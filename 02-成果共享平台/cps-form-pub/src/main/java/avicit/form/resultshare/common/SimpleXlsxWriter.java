package avicit.form.resultshare.common;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 极简 XLSX（OOXML）写出器。
 *
 * <p>用于 #42 导出：本项目"不引入新依赖"，故不依赖 Apache POI，
 * 直接用 {@link ZipOutputStream} 手写最小可用的 SpreadsheetML（inline 字符串，单 sheet）。</p>
 *
 * <p>生成结构：{@code [Content_Types].xml / _rels/.rels / xl/workbook.xml /
 * xl/_rels/workbook.xml.rels / xl/worksheets/sheet1.xml}。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public final class SimpleXlsxWriter {

    private static final String ENTRY_CONTENT_TYPES = "[Content_Types].xml";
    private static final String ENTRY_RELS = "_rels/.rels";
    private static final String ENTRY_WORKBOOK = "xl/workbook.xml";
    private static final String ENTRY_WORKBOOK_RELS = "xl/_rels/workbook.xml.rels";
    private static final String ENTRY_SHEET = "xl/worksheets/sheet1.xml";

    private SimpleXlsxWriter() {
        // 工具类，禁止实例化
    }

    /**
     * 写出单 sheet 的 xlsx。
     *
     * @param out     输出流（调用方负责关闭）
     * @param sheetName sheet 名
     * @param headers 表头
     * @param rows    数据行（每行长度应与表头一致，不足补空）
     * @throws IOException 写失败
     */
    public static void write(OutputStream out, String sheetName,
                             List<String> headers, List<List<String>> rows) throws IOException {
        ZipOutputStream zip = new ZipOutputStream(out);
        put(zip, ENTRY_CONTENT_TYPES, contentTypes());
        put(zip, ENTRY_RELS, rels());
        put(zip, ENTRY_WORKBOOK, workbook(sheetName));
        put(zip, ENTRY_WORKBOOK_RELS, workbookRels());
        put(zip, ENTRY_SHEET, sheet(headers, rows));
        zip.finish();
        zip.flush();
    }

    private static void put(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String contentTypes() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                + "</Types>";
    }

    private static String rels() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                + "</Relationships>";
    }

    private static String workbook(String sheetName) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
                + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                + "<sheets><sheet name=\"" + escape(sheetName) + "\" sheetId=\"1\" r:id=\"rId1\"/></sheets>"
                + "</workbook>";
    }

    private static String workbookRels() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
                + "</Relationships>";
    }

    private static String sheet(List<String> headers, List<List<String>> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
        sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>");

        int rowIdx = 1;
        if (headers != null && !headers.isEmpty()) {
            appendRow(sb, rowIdx++, headers);
        }
        if (rows != null) {
            for (List<String> row : rows) {
                appendRow(sb, rowIdx++, row);
            }
        }
        sb.append("</sheetData></worksheet>");
        return sb.toString();
    }

    private static void appendRow(StringBuilder sb, int rowIdx, List<String> cells) {
        sb.append("<row r=\"").append(rowIdx).append("\">");
        if (cells != null) {
            for (int c = 0; c < cells.size(); c++) {
                String value = cells.get(c);
                if (value == null || value.isEmpty()) {
                    continue;
                }
                String ref = columnLetter(c) + rowIdx;
                sb.append("<c r=\"").append(ref).append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                        .append(escape(value)).append("</t></is></c>");
            }
        }
        sb.append("</row>");
    }

    /** 0 -> A, 25 -> Z, 26 -> AA */
    static String columnLetter(int index) {
        StringBuilder sb = new StringBuilder();
        int n = index;
        while (n >= 0) {
            sb.insert(0, (char) ('A' + (n % 26)));
            n = n / 26 - 1;
        }
        return sb.toString();
    }

    private static String escape(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            switch (ch) {
                case '&':
                    sb.append("&amp;");
                    break;
                case '<':
                    sb.append("&lt;");
                    break;
                case '>':
                    sb.append("&gt;");
                    break;
                case '"':
                    sb.append("&quot;");
                    break;
                case '\'':
                    sb.append("&apos;");
                    break;
                default:
                    if (ch < 0x20 && ch != '\t' && ch != '\n' && ch != '\r') {
                        sb.append(' ');
                    } else {
                        sb.append(ch);
                    }
            }
        }
        return sb.toString();
    }
}
