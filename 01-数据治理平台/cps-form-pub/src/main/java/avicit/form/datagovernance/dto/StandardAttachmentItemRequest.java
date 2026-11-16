package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotNull;

/**
 * 标准文档附件 - 关联标准条目请求 DTO
 *
 * <p>用于 PUT /api/form/standard-attachment/{id}/item 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class StandardAttachmentItemRequest {

    /** 关联的标准条目 ID */
    @NotNull
    private Long itemId;

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }
}
