package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotNull;

/**
 * 质量规则 - 克隆请求 DTO
 *
 * <p>用于 POST /api/form/quality/rules/{id}/clone 端点，
 * 仅需提供新规则名，其余字段由源规则复制。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class QualityRuleCloneRequest {

    /** 新规则名 */
    @NotNull
    private String newRuleName;

    public String getNewRuleName() { return newRuleName; }
    public void setNewRuleName(String newRuleName) { this.newRuleName = newRuleName; }
}
