package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * 标准文档附件 - 确认解析条目请求 DTO
 *
 * <p>用于 POST /api/form/standard-attachment/{id}/confirm 端点。</p>
 *
 * <p>前端将用户评审后的条目列表提交到此端点，系统将其导入为正式标准条目。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class StandardAttachmentConfirmRequest {

    /**
     * 用户评审后的条目列表（动态结构，每项为一个 Map）
     *
     * <p>由于条目字段由 AI 解析结果决定、结构灵活，这里保留 {@code List<Map<String, Object>>}
     * 而非强类型对象，待后续 AI 解析契约稳定后再考虑细化。</p>
     */
    @NotEmpty
    private List<Map<String, Object>> items;

    /** 标准目录 ID */
    @NotNull
    private Long catalogId;

    /** 创建人（可选，默认 SYSTEM） */
    private String createdBy;

    public List<Map<String, Object>> getItems() { return items; }
    public void setItems(List<Map<String, Object>> items) { this.items = items; }

    public Long getCatalogId() { return catalogId; }
    public void setCatalogId(Long catalogId) { this.catalogId = catalogId; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
}
