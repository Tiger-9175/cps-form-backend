package avicit.form.datagovernance.dto;

/**
 * 质量问题标记已修复请求 DTO
 *
 * <p>用于 PUT /api/form/quality/issues/mark-fixed/{id} 端点的请求体。</p>
 *
 * <p>当前服务实现仅依赖 path 中的 id，请求体字段为可选（保留扩展空间，
 * 便于后续补充修复说明、修复人等字段）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class QualityIssueMarkFixedRequest {

    /** 修复说明（可选，便于后续扩展） */
    private String fixSummary;

    /** 修复人（可选，便于后续扩展） */
    private String fixedBy;

    public String getFixSummary() {
        return fixSummary;
    }

    public void setFixSummary(String fixSummary) {
        this.fixSummary = fixSummary;
    }

    public String getFixedBy() {
        return fixedBy;
    }

    public void setFixedBy(String fixedBy) {
        this.fixedBy = fixedBy;
    }
}
