package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 业务对象-表映射实体 (BUSINESS_OBJECT_TABLE)
 *
 * <p>记录业务对象与物理表的多对多映射关系，并标注该表在业务对象中承担的角色。
 * 继承 {@link BaseEntity}，自动获得 id/createTime/updateTime/createBy/updateBy 等审计字段。</p>
 *
 * <p><b>字段与数据库列映射</b>：</p>
 * <ul>
 *   <li>businessObjectId ↔ BUSINESS_OBJECT_ID 业务对象ID</li>
 *   <li>tableName ↔ TABLE_NAME 物理表名</li>
 *   <li>tablespaceName ↔ TABLESPACE_NAME 表空间</li>
 *   <li>businessRole ↔ BUSINESS_ROLE 业务角色</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class BusinessObjectTable extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 关联业务对象ID（关联 BUSINESS_OBJECT） */
    private Long businessObjectId;
    /** 物理表名 */
    private String tableName;
    /** 表空间名 */
    private String tablespaceName;
    /** 业务角色：master-主表 / fact-事实表 / dim-维度表 / ref-参考表 */
    private String businessRole;
    /** 描述说明 */
    private String description;

    public Long getBusinessObjectId() { return businessObjectId; }
    public void setBusinessObjectId(Long businessObjectId) { this.businessObjectId = businessObjectId; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getTablespaceName() { return tablespaceName; }
    public void setTablespaceName(String tablespaceName) { this.tablespaceName = tablespaceName; }

    public String getBusinessRole() { return businessRole; }
    public void setBusinessRole(String businessRole) { this.businessRole = businessRole; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
