package avicit.form.datagovernance.dto;

/**
 * 数据标准绑定合规状态更新 - 请求 DTO
 *
 * <p>用于 PUT /api/form/standard-binding/{id}/compliant 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class StandardCompliantUpdateRequest {

    /** 是否合规：0/1，可选，默认 0 */
    private Integer isCompliant;
    /** 检查结果说明，可选 */
    private String checkResult;

    public Integer getIsCompliant() { return isCompliant; }
    public void setIsCompliant(Integer isCompliant) { this.isCompliant = isCompliant; }

    public String getCheckResult() { return checkResult; }
    public void setCheckResult(String checkResult) { this.checkResult = checkResult; }
}
