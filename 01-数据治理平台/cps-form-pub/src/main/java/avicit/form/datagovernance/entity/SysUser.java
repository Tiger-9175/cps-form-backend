package avicit.form.datagovernance.entity;

/**
 * 系统用户实体 (SYS_USER)
 *
 * <p>存储本项目所有可操作用户，USER_CODE 对应项目中 OWNER_USER / APPLICANT 等字段。
 * 内网部署后由 DBA JOB 从公司 HR 系统同步，MAPPING_HR_ID 为映射桥梁。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-23
 */
public class SysUser {

    private Long id;
    private String userCode;
    private String userName;
    private String email;
    private String phone;
    private String status;          // ACTIVE / DISABLED / RESIGNED
    private Long defaultOrgId;

    /** 公司HR系统的员工ID（DBA JOB 同步） */
    private String mappingHrId;
    /** 公司HR系统的账号 */
    private String mappingHrAccount;
    /** 最近一次从HR同步的时间 */
    private java.util.Date mappingLastSync;

    private java.util.Date createTime;
    private java.util.Date updateTime;
    private String remark;

    // ============ Getter/Setter ============

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUserCode() { return userCode; }
    public void setUserCode(String userCode) { this.userCode = userCode; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getDefaultOrgId() { return defaultOrgId; }
    public void setDefaultOrgId(Long defaultOrgId) { this.defaultOrgId = defaultOrgId; }

    public String getMappingHrId() { return mappingHrId; }
    public void setMappingHrId(String mappingHrId) { this.mappingHrId = mappingHrId; }

    public String getMappingHrAccount() { return mappingHrAccount; }
    public void setMappingHrAccount(String mappingHrAccount) { this.mappingHrAccount = mappingHrAccount; }

    public java.util.Date getMappingLastSync() { return mappingLastSync; }
    public void setMappingLastSync(java.util.Date mappingLastSync) { this.mappingLastSync = mappingLastSync; }

    public java.util.Date getCreateTime() { return createTime; }
    public void setCreateTime(java.util.Date createTime) { this.createTime = createTime; }

    public java.util.Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(java.util.Date updateTime) { this.updateTime = updateTime; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    // ============ 行为方法（富领域模型） ============

    /** 用户是否处于正常激活状态 */
    public boolean isActive() {
        return "ACTIVE".equals(status);
    }

    /** 用户是否已被禁用 */
    public boolean isDisabled() {
        return "DISABLED".equals(status);
    }

    /** 用户是否已离职 */
    public boolean isResigned() {
        return "RESIGNED".equals(status);
    }

    /**
     * 验证用户是否可用于登录。
     * 替代各处散落的 {@code "ACTIVE".equals(user.getStatus())} 字符串判断。
     *
     * @throws IllegalStateException 如果用户状态非 ACTIVE
     */
    public void assertCanLogin() {
        if (!isActive()) {
            throw new IllegalStateException(
                    "用户 [" + userCode + "] 状态为 " + status + "，不允许登录");
        }
    }
}
