package avicit.form.resultshare.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 成果批量状态变更请求（勾选多条 → 批量发布）。
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
public class ResultRecordBatchStatusRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 成果主键集合（上限 500） */
    private List<Long> ids = new ArrayList<Long>();

    /** 目标状态：DRAFT / PUBLISHED / UNPUBLISHED */
    private String status;

    public List<Long> getIds() {
        return ids;
    }

    public void setIds(List<Long> ids) {
        this.ids = ids;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
