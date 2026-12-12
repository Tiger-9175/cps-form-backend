package avicit.form.annotation.service;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.annotation.common.BizException;
import avicit.form.annotation.dao.DatasetDao;
import avicit.form.annotation.entity.AnDatasetItem;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 文档解析：xlsx 转单元格网格（带 Excel 坐标），PDF 转分页文本。
 * 仅用于工作台预览与字段预填，不改变原始文件。
 */
@DS("lcqd")
@Service("andocParseService")
public class DocParseService {

    private static final int MAX_SHEETS = 5;
    private static final int MAX_ROWS = 120;
    private static final int MAX_COLS = 30;
    private static final int MAX_PAGES = 50;

    @Value("${annotation.file-dir:./data/annotation-files}")
    private String fileDir;

    @Autowired
    private DatasetDao datasetDao;

    public Map<String, Object> parse(Long itemId) {
        AnDatasetItem item = datasetDao.selectItemById(itemId);
        if (item == null) {
            throw new BizException("样本不存在");
        }
        String fileName = item.getFileName() == null ? "" : item.getFileName().toLowerCase();
        File file = resolve(item);
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("itemId", itemId);
        result.put("fileName", item.getFileName());
        if (fileName.endsWith(".xlsx") || fileName.endsWith(".xls")) {
            result.put("type", "xlsx");
            result.put("sheets", parseExcel(file));
        } else if (fileName.endsWith(".pdf")) {
            result.put("type", "pdf");
            result.put("pages", parsePdf(file));
        } else {
            throw new BizException("暂只支持 xlsx / xls / pdf 预览");
        }
        return result;
    }

    private File resolve(AnDatasetItem item) {
        if (isBlank(item.getFilePath())) {
            throw new BizException("样本没有文件路径");
        }
        try {
            File root = new File(fileDir).getCanonicalFile();
            File file = new File(root, item.getFilePath()).getCanonicalFile();
            if (!file.getPath().startsWith(root.getPath() + File.separator)) {
                throw new BizException("非法的文件路径");
            }
            if (!file.exists()) {
                throw new BizException("文件不存在：" + item.getFilePath());
            }
            return file;
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException("文件路径解析失败：" + e.getMessage(), e);
        }
    }

    private JSONArray parseExcel(File file) {
        JSONArray sheets = new JSONArray();
        DataFormatter formatter = new DataFormatter();
        try (Workbook workbook = WorkbookFactory.create(file)) {
            int sheetCount = Math.min(workbook.getNumberOfSheets(), MAX_SHEETS);
            for (int s = 0; s < sheetCount; s++) {
                Sheet sheet = workbook.getSheetAt(s);
                JSONArray rows = new JSONArray();
                int lastRow = Math.min(sheet.getLastRowNum(), MAX_ROWS - 1);
                for (int r = 0; r <= lastRow; r++) {
                    Row row = sheet.getRow(r);
                    if (row == null) {
                        continue;
                    }
                    JSONObject cells = new JSONObject();
                    int lastCell = Math.min(row.getLastCellNum(), MAX_COLS);
                    for (int c = 0; c < lastCell; c++) {
                        Cell cell = row.getCell(c);
                        if (cell == null) {
                            continue;
                        }
                        String value = formatter.formatCellValue(cell);
                        if (!isBlank(value)) {
                            cells.put(colName(c), value.trim());
                        }
                    }
                    if (!cells.isEmpty()) {
                        JSONObject rowJson = new JSONObject();
                        rowJson.put("r", r + 1);
                        rowJson.put("cells", cells);
                        rows.add(rowJson);
                    }
                }
                JSONObject sheetJson = new JSONObject();
                sheetJson.put("name", sheet.getSheetName());
                sheetJson.put("rows", rows);
                sheets.add(sheetJson);
            }
        } catch (Exception e) {
            throw new BizException("Excel 解析失败：" + e.getMessage(), e);
        }
        return sheets;
    }

    private JSONArray parsePdf(File file) {
        JSONArray pages = new JSONArray();
        try (PDDocument document = PDDocument.load(file)) {
            PDFTextStripper stripper = new PDFTextStripper();
            int pageCount = Math.min(document.getNumberOfPages(), MAX_PAGES);
            for (int p = 1; p <= pageCount; p++) {
                stripper.setStartPage(p);
                stripper.setEndPage(p);
                JSONObject page = new JSONObject();
                page.put("page", p);
                page.put("text", stripper.getText(document));
                pages.add(page);
            }
        } catch (Exception e) {
            throw new BizException("PDF 解析失败：" + e.getMessage(), e);
        }
        return pages;
    }

    private String colName(int index) {
        StringBuilder sb = new StringBuilder();
        int n = index;
        while (n >= 0) {
            sb.insert(0, (char) ('A' + n % 26));
            n = n / 26 - 1;
        }
        return sb.toString();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
