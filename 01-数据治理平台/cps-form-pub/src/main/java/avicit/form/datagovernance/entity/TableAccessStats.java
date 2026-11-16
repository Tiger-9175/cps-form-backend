package avicit.form.datagovernance.entity;

/**
 * 资产访问统计实体 (TABLE_ACCESS_STATS)
 * 记录对数据资产的各类访问行为，用于热度计算
 *
 * @author datagovernance Team
 */
public class TableAccessStats {

    private Long id;
    private String tableName;
    private String userName;
    private String accessType;
    private String accessTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getAccessType() { return accessType; }
    public void setAccessType(String accessType) { this.accessType = accessType; }

    public String getAccessTime() { return accessTime; }
    public void setAccessTime(String accessTime) { this.accessTime = accessTime; }
}
