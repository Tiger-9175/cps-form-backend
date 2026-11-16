package avicit.form.datagovernance.dto;

import java.util.List;

/**
 * 字段血缘构建 - 请求 DTO
 *
 * <p>用于 POST /api/form/column-lineage/build 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class ColumnLineageBuildRequest {

    /** 兼容旧契约：单一所属者，可选。优先使用 owners。 */
    private String owner;

    /** 按用户勾选拟扫描的 schema/表空间集合；为空表示扫描受控清单 QUALITY_MONITOR_SCOPE 中已启用的全部治理 schema。 */
    private List<String> owners;

    public String getOwner() { return owner; }
    public void setOwner(String owner) { this.owner = owner; }

    public List<String> getOwners() { return owners; }
    public void setOwners(List<String> owners) { this.owners = owners; }
}
