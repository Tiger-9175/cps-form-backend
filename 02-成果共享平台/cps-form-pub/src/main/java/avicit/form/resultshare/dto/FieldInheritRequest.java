package avicit.form.resultshare.dto;

import java.io.Serializable;

/**
 * 字段继承请求体（POST /result-field-def/inherit，对应 §7.1 #14）。
 *
 * <p>把 {@code fromCategoryId} 的字段定义复制一份到 {@code categoryId}（重新生成 fieldKey）。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class FieldInheritRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 目标分类（继承到） */
    private Long categoryId;

    /** 来源分类（从这继承） */
    private Long fromCategoryId;

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public Long getFromCategoryId() {
        return fromCategoryId;
    }

    public void setFromCategoryId(Long fromCategoryId) {
        this.fromCategoryId = fromCategoryId;
    }
}
