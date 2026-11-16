package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 批量标记异议请求 DTO
 *
 * <p>用于 POST /api/form/changes/batch-reject 端点的请求体。</p>
 *
 * <p>Service 层 batchRejectChanges 方法已强类型化为 (List&lt;Long&gt;, String)，
 * Controller 直接从本 DTO 取 ids 和 remark 透传给 Service。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class ChangeBatchRejectRequest {

    /** 待标记异议的变更 ID 列表，必填 */
    @NotEmpty
    private List<Long> ids;
    /** 异议备注，可选，默认空字符串 */
    private String remark;

    public List<Long> getIds() { return ids; }
    public void setIds(List<Long> ids) { this.ids = ids; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
