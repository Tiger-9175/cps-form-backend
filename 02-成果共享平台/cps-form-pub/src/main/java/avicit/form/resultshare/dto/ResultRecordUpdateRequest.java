package avicit.form.resultshare.dto;

import avicit.form.resultshare.entity.ResultRecord;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 编辑成果记录请求（PUT /api/form/result-record/{id}）。
 *
 * <p>values 语义同 {@link ResultRecordCreateRequest}；分类不可变更（不含 categoryId）。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class ResultRecordUpdateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 动态字段值：fieldKey -> 值 */
    private Map<String, String> values = new LinkedHashMap<String, String>();

    /** DRAFT / PUBLISHED / UNPUBLISHED */
    private String status;

    /** 操作人（由 Controller 从 X-User-Id 注入） */
    private String operator;

    /** 转换为实体（仅承载可更新字段；冗余列与 SEARCH_TEXT 由 Service 重算） */
    public ResultRecord toEntity() {
        ResultRecord e = new ResultRecord();
        e.setStatus(status);
        e.setUpdateBy(operator);
        return e;
    }

    public Map<String, String> getValues() {
        return values;
    }

    public void setValues(Map<String, String> values) {
        this.values = values;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }
}
