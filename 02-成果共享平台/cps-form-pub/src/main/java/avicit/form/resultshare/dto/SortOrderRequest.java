package avicit.form.resultshare.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 批量排序请求体（PUT /result-field-def/sort，对应 §7.1 #13）。
 *
 * <p>{@code ids} 为按目标显示顺序排列的主键列表。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class SortOrderRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键列表（顺序即目标 sortNo 顺序） */
    private List<Long> ids = new ArrayList<Long>();

    public List<Long> getIds() {
        return ids;
    }

    public void setIds(List<Long> ids) {
        this.ids = ids;
    }
}
