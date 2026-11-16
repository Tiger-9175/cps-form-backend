package avicit.form.resultshare.dto;

import java.io.Serializable;

/**
 * 状态更新请求体（PUT .../{id}/status，对应 §7.1 #12 上架/停用）。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class StatusUpdateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** ENABLED / DISABLED */
    private String status;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
