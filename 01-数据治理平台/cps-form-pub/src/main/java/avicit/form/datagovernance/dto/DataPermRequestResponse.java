package avicit.form.datagovernance.dto;

/**
 * 数据权限申请 - 响应 DTO
 *
 * <p>包含所有字段（含 id/createTime/updateTime/createBy/updateBy）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class DataPermRequestResponse {

    /** 主键 ID */
    private Long id;
    /** 创建时间 */
    private String createTime;
    /** 更新时间 */
    private String updateTime;
    /** 创建人 */
    private String createBy;
    /** 更新人 */
    private String updateBy;

    /** 表名 */
    private String tableName;

    /** 表空间 */
    private String tablespace;

    /** 权限级别:READ/READ_WRITE/EXPORT */
    private String permLevel;

    /** 授权人 */
    private String grantedBy;

    /** 授权时间 */
    private String grantTime;

    /** 过期时间 */
    private String expireTime;

    /** 状态:ACTIVE/EXPIRING/EXPIRED */
    private String status;

    /** 申请人 */
    private String applicant;

    /** 申请原因 */
    private String reason;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getTablespace() { return tablespace; }
    public void setTablespace(String tablespace) { this.tablespace = tablespace; }

    public String getPermLevel() { return permLevel; }
    public void setPermLevel(String permLevel) { this.permLevel = permLevel; }

    public String getGrantedBy() { return grantedBy; }
    public void setGrantedBy(String grantedBy) { this.grantedBy = grantedBy; }

    public String getGrantTime() { return grantTime; }
    public void setGrantTime(String grantTime) { this.grantTime = grantTime; }

    public String getExpireTime() { return expireTime; }
    public void setExpireTime(String expireTime) { this.expireTime = expireTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getApplicant() { return applicant; }
    public void setApplicant(String applicant) { this.applicant = applicant; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

}