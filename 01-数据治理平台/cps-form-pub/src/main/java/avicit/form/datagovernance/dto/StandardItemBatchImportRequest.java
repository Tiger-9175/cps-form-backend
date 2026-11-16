package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * 数据标准条目批量导入 - 请求 DTO
 *
 * <p>用于 POST /api/form/standard-item/batch-import 端点。</p>
 *
 * <p>请求体示例：
 * <pre>
 * { catalogId, items: [{ itemName, standardType, severity, standardValue, description, sourceRef }] }
 * </pre>
 * 注意：Service 层 batchImportItems 仍接收 Map，Controller 内将本 DTO 转为 Map 透传。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class StandardItemBatchImportRequest {

    /** 所属目录 ID，必填 */
    @NotNull
    private Long catalogId;
    /** 待导入的条目列表，必填，元素为字段键值对 */
    @NotEmpty
    private List<Map<String, Object>> items;

    public Long getCatalogId() { return catalogId; }
    public void setCatalogId(Long catalogId) { this.catalogId = catalogId; }

    public List<Map<String, Object>> getItems() { return items; }
    public void setItems(List<Map<String, Object>> items) { this.items = items; }
}
