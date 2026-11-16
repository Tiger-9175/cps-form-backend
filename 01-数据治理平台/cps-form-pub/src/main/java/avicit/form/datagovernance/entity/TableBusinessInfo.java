package avicit.form.datagovernance.entity;

/**
 * 表业务信息视图实体 (getTableBusinessMeta 查询结果)
 * 联表查询 TABLE_BUSINESS_META + BUSINESS_DOMAIN 的轻量视图
 *
 * @author datagovernance Team
 */
public class TableBusinessInfo {

    private String tableName;
    private String businessName;
    private String businessDesc;
    private String dataOwner;
    private String domainName;
    private String domainDesc;

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getBusinessName() { return businessName; }
    public void setBusinessName(String businessName) { this.businessName = businessName; }

    public String getBusinessDesc() { return businessDesc; }
    public void setBusinessDesc(String businessDesc) { this.businessDesc = businessDesc; }

    public String getDataOwner() { return dataOwner; }
    public void setDataOwner(String dataOwner) { this.dataOwner = dataOwner; }

    public String getDomainName() { return domainName; }
    public void setDomainName(String domainName) { this.domainName = domainName; }

    public String getDomainDesc() { return domainDesc; }
    public void setDomainDesc(String domainDesc) { this.domainDesc = domainDesc; }
}
