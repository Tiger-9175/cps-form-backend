package avicit.form.datagovernance.dto;

import avicit.form.datagovernance.entity.DataStandardItem;

/**
 * 数据标准条目视图对象（VO）
 *
 * <p>继承 {@link DataStandardItem}，扩展 JOIN 查询所需的关联字段（如目录名称），
 * 用于 DAO 层 selectByPage/selectById 等带 JOIN 的查询返回。</p>
 *
 * <p><b>设计说明</b>：</p>
 * <ul>
 *   <li>主表字段（id/itemCode/itemName/...）由父类 {@link DataStandardItem} 提供</li>
 *   <li>关联字段（catalogName）由本类扩展，对应 SQL 中 LEFT JOIN DG_DATA_STANDARD_CATALOG</li>
 *   <li>使用 resultType 自动映射时，列别名需与字段名（驼峰）一致，例如 CATALOG_NAME AS "catalogName"</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class DataStandardItemVO extends DataStandardItem {

    private static final long serialVersionUID = 1L;

    /** 所属目录名称（JOIN DG_DATA_STANDARD_CATALOG 获取） */
    private String catalogName;

    public String getCatalogName() {
        return catalogName;
    }

    public void setCatalogName(String catalogName) {
        this.catalogName = catalogName;
    }
}
