package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 质量问题实体 (QUALITY_ISSUE 查询结果视图)
 *
 * <p>用于 SchemaMonitor 模块问题列表、分页、分布统计。
 * 继承 {@link BaseEntity}，复用主键 id 与审计字段（createTime/updateTime/createBy/updateBy），
 * 本类仅保留业务字段。</p>
 *
 * <p><b>字段说明</b>：foundTime 为业务字段（问题发现时间），不同于 createTime（记录创建时间），
 * 因此保留在子类中。status 为业务状态（OPEN/FIXED/IGNORED），亦保留。</p>
 *
 * <p>同时作为 DAO 查询参数载体（强类型替代 Map），
 * 包含分页/关键字等动态 SQL 条件字段。</p>
 *
 * @author datagovernance Team
 */
public class QualityIssue extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 表空间（业务域） */
    private String tableOwner;
    /** 表名 */
    private String tableName;
    /** 表空间名称（展示用，冗余字段） */
    private String tablespaceName;
    /** 表空间标识 */
    private String tablespace;
    /** 问题类型（如 MISSING_FK、NAMING_CONVENTION） */
    private String issueType;
    /** 列名（针对字段级问题） */
    private String columnName;
    /** 规则名称 */
    private String ruleName;
    /** 规则类型 */
    private String ruleType;
    /** 问题描述 */
    private String description;
    /** 修复建议 */
    private String suggestion;
    /** 严重程度（HIGH/MEDIUM/LOW） */
    private String severity;
    /** 问题发现时间（业务字段，非审计字段） */
    private String foundTime;
    /** 业务状态，取值见 {@link avicit.form.datagovernance.common.constant.QualityIssueStatus} */
    private String status;

    /** 问题族编号（QG+序号，同族问题一致；P0-8 引入） */
    private String issueGroupId;
    /** 根因键：问题类型@所属库，问题族的可读标识（P0-8 引入） */
    private String rootCauseKey;
    /** 同族影响对象数（问题族规模；P0-8 引入） */
    private Integer affectedCount;
    /** 整改模式：L0 自动整改 / L1 脚本待审 / L2 工单派发 / L3 仅告警（P0-8 引入） */
    private String fixMode;
    /** 责任部门（派单用，P2 阶段填充；P0-7 预留字段） */
    private String ownerDept;

    // ========== 检查任务关联（方案A，2026-09-12） ==========
    // 既作查询结果字段（SELECT ... AS "firstTaskId"），
    // 也作查询条件（listIssues 里把接口参数 taskId 设到 lastTaskId 上，即可按"最近命中"过滤）。
    /** 首次发现该问题的检查任务 ID（只写一次，此后不变；历史数据为 null） */
    private Long firstTaskId;
    /** 最近一次命中该问题的检查任务 ID（每次检查刷新，含复现） */
    private Long lastTaskId;
    /** 被检查命中的累计次数（初始 1；用于识别反复出现的问题） */
    private Integer hitCount;

    // ========== 查询参数字段（非持久化，仅用于 MyBatis 动态 SQL 传参） ==========
    private Integer pageNum;
    private Integer pageSize;
    private String keyword;

    public String getTableOwner() { return tableOwner; }
    public void setTableOwner(String tableOwner) { this.tableOwner = tableOwner; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getTablespaceName() { return tablespaceName; }
    public void setTablespaceName(String tablespaceName) { this.tablespaceName = tablespaceName; }

    public String getTablespace() { return tablespace; }
    public void setTablespace(String tablespace) { this.tablespace = tablespace; }

    public String getIssueType() { return issueType; }
    public void setIssueType(String issueType) { this.issueType = issueType; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public String getRuleType() { return ruleType; }
    public void setRuleType(String ruleType) { this.ruleType = ruleType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getSuggestion() { return suggestion; }
    public void setSuggestion(String suggestion) { this.suggestion = suggestion; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getFoundTime() { return foundTime; }
    public void setFoundTime(String foundTime) { this.foundTime = foundTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getIssueGroupId() { return issueGroupId; }
    public void setIssueGroupId(String issueGroupId) { this.issueGroupId = issueGroupId; }

    public String getRootCauseKey() { return rootCauseKey; }
    public void setRootCauseKey(String rootCauseKey) { this.rootCauseKey = rootCauseKey; }

    public Integer getAffectedCount() { return affectedCount; }
    public void setAffectedCount(Integer affectedCount) { this.affectedCount = affectedCount; }

    public String getFixMode() { return fixMode; }
    public void setFixMode(String fixMode) { this.fixMode = fixMode; }

    public String getOwnerDept() { return ownerDept; }
    public void setOwnerDept(String ownerDept) { this.ownerDept = ownerDept; }

    public Long getFirstTaskId() { return firstTaskId; }
    public void setFirstTaskId(Long firstTaskId) { this.firstTaskId = firstTaskId; }

    public Long getLastTaskId() { return lastTaskId; }
    public void setLastTaskId(Long lastTaskId) { this.lastTaskId = lastTaskId; }

    public Integer getHitCount() { return hitCount; }
    public void setHitCount(Integer hitCount) { this.hitCount = hitCount; }

    // ========== 查询参数 getter/setter ==========
    public Integer getPageNum() { return pageNum; }
    public void setPageNum(Integer pageNum) { this.pageNum = pageNum; }

    public Integer getPageSize() { return pageSize; }
    public void setPageSize(Integer pageSize) { this.pageSize = pageSize; }

    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }

    // ============ 行为方法（富领域模型） ============

    /**
     * 问题状态枚举。
     * 与 {@link #status} 字段（String）一一对应，提供类型安全的访问方式。
     *
     * <p>注意：当前仍使用字符串持久化（MyBatis 兼容），
     * 此枚举仅用于行为方法的内部判断，不替换字段类型。</p>
     */
    public enum IssueStatus {
        OPEN, FIXED, IGNORED;

        /** 从字符串（不区分大小写）安全转换为枚举，非法值默认为 OPEN */
        public static IssueStatus from(String s) {
            if (s == null) return OPEN;
            try {
                return valueOf(s.toUpperCase());
            } catch (IllegalArgumentException e) {
                return OPEN;
            }
        }
    }

    /** 获取类型安全的状态枚举 */
    public IssueStatus status() {
        return IssueStatus.from(this.status);
    }

    /** 问题是否仍未解决 */
    public boolean isOpen() {
        return IssueStatus.OPEN == status();
    }

    /** 问题是否已标记为修复 */
    public boolean isFixed() {
        return IssueStatus.FIXED == status();
    }

    /** 问题是否已被忽略 */
    public boolean isIgnored() {
        return IssueStatus.IGNORED == status();
    }

    /** 是否为高严重度问题 */
    public boolean isHighSeverity() {
        return "HIGH".equalsIgnoreCase(this.severity);
    }

    /**
     * 当前状态下是否可以执行"验证修复"操作。
     * FIXED 和 IGNORED 状态可以进行验证。
     */
    public boolean canVerifyFix() {
        return isFixed() || isIgnored();
    }
}
