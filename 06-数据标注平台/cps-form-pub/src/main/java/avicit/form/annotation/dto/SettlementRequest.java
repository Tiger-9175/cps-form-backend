package avicit.form.annotation.dto;

import java.util.Date;

/** 结算单生成请求。 */
public class SettlementRequest {

    private Date periodStart;
    private Date periodEnd;
    /** 为空表示全部标注员 */
    private String userId;

    public Date getPeriodStart() { return periodStart; }
    public void setPeriodStart(Date periodStart) { this.periodStart = periodStart; }

    public Date getPeriodEnd() { return periodEnd; }
    public void setPeriodEnd(Date periodEnd) { this.periodEnd = periodEnd; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
}
