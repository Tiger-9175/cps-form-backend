package avicit.form.resultshare.dto;

import java.io.Serializable;

/**
 * 对外开放接口 —— 成果清单行（只有四列）。
 *
 * <p>外部系统按需拉取全量数据用，刻意保持扁平：不含动态字段、不含内部主键。</p>
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
public class OpenResultItem implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 成果类型编码 */
    private String categoryCode;

    /** 成果类型名称 */
    private String categoryName;

    /** 成果编号 */
    private String resultCode;

    /** 成果名称 */
    private String resultName;

    public String getCategoryCode() {
        return categoryCode;
    }

    public void setCategoryCode(String categoryCode) {
        this.categoryCode = categoryCode;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getResultCode() {
        return resultCode;
    }

    public void setResultCode(String resultCode) {
        this.resultCode = resultCode;
    }

    public String getResultName() {
        return resultName;
    }

    public void setResultName(String resultName) {
        this.resultName = resultName;
    }
}
