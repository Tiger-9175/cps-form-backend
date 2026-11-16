package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 关系批量操作 - 请求 DTO（仅 ID 列表）
 *
 * <p>用于 POST /api/form/relation/batch-delete、batch-restore 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class RelationBatchIdsRequest {

    /** 关系 ID 列表 */
    @NotEmpty
    private List<Long> ids;

    public List<Long> getIds() { return ids; }
    public void setIds(List<Long> ids) { this.ids = ids; }
}
