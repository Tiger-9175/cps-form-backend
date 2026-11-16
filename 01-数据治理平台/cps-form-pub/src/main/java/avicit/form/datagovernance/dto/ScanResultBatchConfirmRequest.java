package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 分类扫描结果批量确认 - 请求 DTO
 *
 * <p>用于 PUT /api/form/classification-scan/results/batch-confirm 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class ScanResultBatchConfirmRequest {

    /** 待确认的扫描结果 ID 列表，必填 */
    @NotEmpty
    private List<Long> ids;
    /** 确认状态，可选，默认 CONFIRMED */
    private String confirmStatus;
    /** 确认人，可选，默认 SYSTEM */
    private String confirmedBy;
    /** 确认分级，可选 */
    private String confirmedGrade;
    /** 确认分类 ID，可选 */
    private Long confirmedCategoryId;

    public List<Long> getIds() { return ids; }
    public void setIds(List<Long> ids) { this.ids = ids; }

    public String getConfirmStatus() { return confirmStatus; }
    public void setConfirmStatus(String confirmStatus) { this.confirmStatus = confirmStatus; }

    public String getConfirmedBy() { return confirmedBy; }
    public void setConfirmedBy(String confirmedBy) { this.confirmedBy = confirmedBy; }

    public String getConfirmedGrade() { return confirmedGrade; }
    public void setConfirmedGrade(String confirmedGrade) { this.confirmedGrade = confirmedGrade; }

    public Long getConfirmedCategoryId() { return confirmedCategoryId; }
    public void setConfirmedCategoryId(Long confirmedCategoryId) { this.confirmedCategoryId = confirmedCategoryId; }
}
