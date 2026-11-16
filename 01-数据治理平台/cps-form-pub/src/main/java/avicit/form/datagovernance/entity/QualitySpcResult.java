package avicit.form.datagovernance.entity;

import java.io.Serializable;

/**
 * 质量SPC控制图结果实体
 *
 * @author datagovernance Team
 */
public class QualitySpcResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 规则ID */
    private Long ruleId;
    /** 表名 */
    private String tableName;
    /** 检查日期 */
    private String checkDate;
    /** 检查总数 */
    private Long checkCount;
    /** 失败数 */
    private Long failCount;
    /** 失败率 */
    private Double failRate;
    /** 上控制限 */
    private Double ucl;
    /** 下控制限 */
    private Double lcl;
    /** 中心线 */
    private Double cl;
    /** 西格玛水平 */
    private Double sigmaLevel;
    /** 是否失控 */
    private String isOutOfControl;
    /** 失控规则 */
    private String outOfControlRule;
    /** 创建时间 */
    private String createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRuleId() { return ruleId; }
    public void setRuleId(Long ruleId) { this.ruleId = ruleId; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getCheckDate() { return checkDate; }
    public void setCheckDate(String checkDate) { this.checkDate = checkDate; }

    public Long getCheckCount() { return checkCount; }
    public void setCheckCount(Long checkCount) { this.checkCount = checkCount; }

    public Long getFailCount() { return failCount; }
    public void setFailCount(Long failCount) { this.failCount = failCount; }

    public Double getFailRate() { return failRate; }
    public void setFailRate(Double failRate) { this.failRate = failRate; }

    public Double getUcl() { return ucl; }
    public void setUcl(Double ucl) { this.ucl = ucl; }

    public Double getLcl() { return lcl; }
    public void setLcl(Double lcl) { this.lcl = lcl; }

    public Double getCl() { return cl; }
    public void setCl(Double cl) { this.cl = cl; }

    public Double getSigmaLevel() { return sigmaLevel; }
    public void setSigmaLevel(Double sigmaLevel) { this.sigmaLevel = sigmaLevel; }

    public String getIsOutOfControl() { return isOutOfControl; }
    public void setIsOutOfControl(String isOutOfControl) { this.isOutOfControl = isOutOfControl; }

    public String getOutOfControlRule() { return outOfControlRule; }
    public void setOutOfControlRule(String outOfControlRule) { this.outOfControlRule = outOfControlRule; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
}
