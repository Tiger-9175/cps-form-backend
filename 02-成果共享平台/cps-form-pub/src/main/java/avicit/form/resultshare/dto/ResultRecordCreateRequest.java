package avicit.form.resultshare.dto;

import avicit.form.resultshare.entity.ResultRecord;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 新增成果记录请求（POST /api/form/result-record）。
 *
 * <h3>values 约定</h3>
 * <ul>
 *   <li>key = {@code fieldKey}（如 {@code field_0001}），value = 该字段的字符串值；</li>
 *   <li><b>{@code ATTACHMENT} 类型字段不入 values</b>（走附件接口，槽位语义）；</li>
 *   <li>多值字段（MULTI_SELECT / TAGS）可用逗号分隔，服务端按类型拆分多行。</li>
 * </ul>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class ResultRecordCreateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 归属分类（须为可挂成果节点） */
    private Long categoryId;

    /** 动态字段值：fieldKey -> 值 */
    private Map<String, String> values = new LinkedHashMap<String, String>();

    /** DRAFT / PUBLISHED / UNPUBLISHED（缺省 DRAFT） */
    private String status;

    /** 操作人（由 Controller 从 X-User-Id 注入） */
    private String operator;

    /**
     * 转换为实体（仅承载主表自身字段；冗余检索列与 SEARCH_TEXT 由 Service 依据字段定义回填）。
     */
    public ResultRecord toEntity() {
        ResultRecord e = new ResultRecord();
        e.setCategoryId(categoryId);
        e.setStatus(status);
        e.setDelFlag("0");
        e.setCreateBy(operator);
        e.setUpdateBy(operator);
        return e;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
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
