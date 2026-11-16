package avicit.form.resultshare.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 试运行结果（POST /api/form/result-sync/preview）。
 *
 * <p>只读预览：不写任何业务表，供管理员在保存配置前确认「源列 → 字段」映射是否正确。</p>
 */
public class ResultSyncPreviewResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 列元数据（与 rows 中每行的 key 一致） */
    private List<ResultSyncColumnMeta> columns = new ArrayList<ResultSyncColumnMeta>();

    /** 前 N 行数据：列名 -> 值（已格式化为字符串） */
    private List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();

    /** 实际返回行数 */
    private int rowCount;

    /** 是否因达到 limit 而截断 */
    private boolean truncated;

    public List<ResultSyncColumnMeta> getColumns() {
        return columns;
    }

    public void setColumns(List<ResultSyncColumnMeta> columns) {
        this.columns = columns;
    }

    public List<Map<String, Object>> getRows() {
        return rows;
    }

    public void setRows(List<Map<String, Object>> rows) {
        this.rows = rows;
    }

    public int getRowCount() {
        return rowCount;
    }

    public void setRowCount(int rowCount) {
        this.rowCount = rowCount;
    }

    public boolean isTruncated() {
        return truncated;
    }

    public void setTruncated(boolean truncated) {
        this.truncated = truncated;
    }
}
