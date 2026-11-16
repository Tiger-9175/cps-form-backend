package avicit.form.datagovernance.dto;

/**
 * 数据量快照采集 - 请求 DTO
 *
 * <p>用于 POST /api/form/growth/collect 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class TableGrowthCollectRequest {

    /** 操作人，可选，默认 SYSTEM */
    private String operator;

    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
}
