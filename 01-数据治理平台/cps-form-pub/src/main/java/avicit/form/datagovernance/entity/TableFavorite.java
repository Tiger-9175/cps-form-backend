package avicit.form.datagovernance.entity;

/**
 * 用户表收藏实体 (TABLE_FAVORITE)
 * 记录用户对数据表的收藏关系
 *
 * @author datagovernance Team
 */
public class TableFavorite {

    private Long id;
    private String userName;
    private String tableName;
    private String favTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getFavTime() { return favTime; }
    public void setFavTime(String favTime) { this.favTime = favTime; }
}
