package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import java.util.List;
import java.util.Map;

/**
 * 关系配置 - 批量新增请求 DTO
 *
 * <p>用于 OracleRelationController 的 batch-add 接口。</p>
 *
 * <p>结构说明：</p>
 * <ul>
 *   <li>childTablespace: 子表所在表空间</li>
 *   <li>childTable: 子表名</li>
 *   <li>pairs: 字段对列表，每对包含 parentTable/parentColumn/childColumn 等信息</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class RelationBatchAddRequest {

    /** 子表表空间 */
    @NotBlank
    private String childTablespace;

    /** 子表名 */
    @NotBlank
    private String childTable;

    /** 字段对列表 */
    @NotEmpty
    private List<Map<String, Object>> pairs;

    public String getChildTablespace() { return childTablespace; }
    public void setChildTablespace(String childTablespace) { this.childTablespace = childTablespace; }

    public String getChildTable() { return childTable; }
    public void setChildTable(String childTable) { this.childTable = childTable; }

    public List<Map<String, Object>> getPairs() { return pairs; }
    public void setPairs(List<Map<String, Object>> pairs) { this.pairs = pairs; }

}
