package avicit.form.resultshare.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 批量导入结果（POST /api/form/result-record/import 的响应体）。
 *
 * <p>按行容忍策略（09 设计 §3.3，决策 D5/U2）：坏行回滚自身并记录进 {@link #errors}，
 * 好行独立提交保留。</p>
 *
 * @author resultshare Team
 * @since 2026-09-29
 */
public class RecordImportResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 解析出的数据行总数（不含表头/示例行/整行空白行） */
    private int total;

    /** 成功创建条数 */
    private int success;

    /** 失败条数（= total - success） */
    private int fail;

    /** 逐行错误明细（行号 / 字段 / 原因） */
    private List<ImportRowError> errors = new ArrayList<ImportRowError>();

    /** 成功创建的记录主键（抽样前 20 条，防止响应过大） */
    private List<Long> createdIds = new ArrayList<Long>();

    /** 新增一个错误明细（供导入编排器与解析器共用） */
    public void addError(int rowNo, String field, String message) {
        errors.add(new ImportRowError(rowNo, field, message));
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public int getSuccess() {
        return success;
    }

    public void setSuccess(int success) {
        this.success = success;
    }

    public int getFail() {
        return fail;
    }

    public void setFail(int fail) {
        this.fail = fail;
    }

    public List<ImportRowError> getErrors() {
        return errors;
    }

    public void setErrors(List<ImportRowError> errors) {
        this.errors = errors == null ? new ArrayList<ImportRowError>() : errors;
    }

    public List<Long> getCreatedIds() {
        return createdIds;
    }

    public void setCreatedIds(List<Long> createdIds) {
        this.createdIds = createdIds == null ? new ArrayList<Long>() : createdIds;
    }

    /**
     * 单行错误明细。
     */
    public static class ImportRowError implements Serializable {

        private static final long serialVersionUID = 1L;

        /** Excel 中的物理行号（1 起算：1=表头、2=示例、3 起为数据） */
        private int rowNo;

        /** 出错字段名（可为空：行级/文件级错误） */
        private String field;

        /** 失败原因 */
        private String message;

        public ImportRowError() {
        }

        public ImportRowError(int rowNo, String field, String message) {
            this.rowNo = rowNo;
            this.field = field;
            this.message = message;
        }

        public int getRowNo() {
            return rowNo;
        }

        public void setRowNo(int rowNo) {
            this.rowNo = rowNo;
        }

        public String getField() {
            return field;
        }

        public void setField(String field) {
            this.field = field;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }
}
