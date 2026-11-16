package avicit.form.resultshare.dto;

import java.io.Serializable;

/**
 * 成果状态变更请求（草稿 / 已发布 / 已下架）。
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
public class ResultRecordStatusRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 目标状态：DRAFT / PUBLISHED / UNPUBLISHED */
    private String status;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
