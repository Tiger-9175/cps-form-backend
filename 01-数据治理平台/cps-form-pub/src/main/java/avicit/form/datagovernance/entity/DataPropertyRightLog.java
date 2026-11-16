package avicit.form.datagovernance.entity;

import java.io.Serializable;

/**
 * 数据产权变更日志实体
 *
 * @author datagovernance Team
 */
public class DataPropertyRightLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 产权ID */
    private Long rightId;
    /** 变更类型 */
    private String changeType;
    /** 旧值 */
    private String oldValue;
    /** 新值 */
    private String newValue;
    /** 变更原因 */
    private String changeReason;
    /** 变更人 */
    private String changeBy;
    /** 变更时间 */
    private String changeTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRightId() { return rightId; }
    public void setRightId(Long rightId) { this.rightId = rightId; }

    public String getChangeType() { return changeType; }
    public void setChangeType(String changeType) { this.changeType = changeType; }

    public String getOldValue() { return oldValue; }
    public void setOldValue(String oldValue) { this.oldValue = oldValue; }

    public String getNewValue() { return newValue; }
    public void setNewValue(String newValue) { this.newValue = newValue; }

    public String getChangeReason() { return changeReason; }
    public void setChangeReason(String changeReason) { this.changeReason = changeReason; }

    public String getChangeBy() { return changeBy; }
    public void setChangeBy(String changeBy) { this.changeBy = changeBy; }

    public String getChangeTime() { return changeTime; }
    public void setChangeTime(String changeTime) { this.changeTime = changeTime; }
}
