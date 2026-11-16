package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 批量确认变更请求 DTO
 *
 * <p>用于 POST /api/form/changes/batch-confirm 端点的请求体。</p>
 *
 * <p>Service 层 batchConfirmChanges 方法已强类型化为 List&lt;Long&gt;，
 * Controller 直接从本 DTO 取 ids 透传给 Service。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class ChangeBatchConfirmRequest {

    /** 待确认的变更 ID 列表，必填 */
    @NotEmpty
    private List<Long> ids;

    public List<Long> getIds() { return ids; }
    public void setIds(List<Long> ids) { this.ids = ids; }
}
