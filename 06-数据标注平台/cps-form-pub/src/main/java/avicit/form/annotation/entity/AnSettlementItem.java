package avicit.form.annotation.entity;

import java.math.BigDecimal;
import java.util.Date;

/** 结算明细（AN_SETTLEMENT_ITEM）：一个任务包只能被结算一次。 */
public class AnSettlementItem {

    private Long id;
    private Long settlementId;
    private Long taskId;
    private Long taskItemId;
    private String taskName;
    private BigDecimal amount;
    private BigDecimal pointAmount;
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getSettlementId() { return settlementId; }
    public void setSettlementId(Long settlementId) { this.settlementId = settlementId; }

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }

    public Long getTaskItemId() { return taskItemId; }
    public void setTaskItemId(Long taskItemId) { this.taskItemId = taskItemId; }

    public String getTaskName() { return taskName; }
    public void setTaskName(String taskName) { this.taskName = taskName; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public BigDecimal getPointAmount() { return pointAmount; }
    public void setPointAmount(BigDecimal pointAmount) { this.pointAmount = pointAmount; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
