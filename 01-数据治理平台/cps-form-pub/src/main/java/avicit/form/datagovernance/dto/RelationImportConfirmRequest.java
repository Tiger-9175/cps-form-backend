package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotEmpty;
import java.util.List;
import java.util.Map;

/**
 * 关系导入确认 - 请求 DTO
 *
 * <p>用于 POST /api/form/relation/import-confirm 端点。</p>
 *
 * <p>rows 字段为 CSV 解析后的关系配置行（动态结构），保留 {@code List<Map<String, Object>>}
 * 而非强类型对象，待后续 CSV 解析契约稳定后再考虑细化。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class RelationImportConfirmRequest {

    /** 待导入的关系配置行 */
    @NotEmpty
    private List<Map<String, Object>> rows;

    public List<Map<String, Object>> getRows() { return rows; }
    public void setRows(List<Map<String, Object>> rows) { this.rows = rows; }
}
