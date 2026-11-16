package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 关系批量审批 - 请求 DTO
 *
 * <p>用于 POST /api/form/relation/batch-approve 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class RelationBatchApproveRequest {

    /** 关系 ID 列表 */
    @NotEmpty
    private List<Long> ids;
    /** 审批动作: approve（默认）/ reject */
    private String action;

    public List<Long> getIds() { return ids; }
    public void setIds(List<Long> ids) { this.ids = ids; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
}
