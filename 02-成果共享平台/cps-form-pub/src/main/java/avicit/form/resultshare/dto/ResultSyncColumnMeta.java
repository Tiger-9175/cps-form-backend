package avicit.form.resultshare.dto;

import java.io.Serializable;

/**
 * 源数据列元数据（由「解析列」按钮返回）。
 *
 * <p>{@code suggestFieldType} 是按 JDBC 类型推断的成果字段类型建议，
 * 仅用于前端预填，最终类型以字段定义（{@code RS_FIELD_DEF.FIELD_TYPE}）为准。</p>
 */
public class ResultSyncColumnMeta implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 源列名（保持驱动返回的原样，通常为大写） */
    private String name;

    /** JDBC 类型名（如 VARCHAR2 / NUMBER / DATE） */
    private String jdbcType;

    /** 建议的成果字段类型码：TEXT/NUMBER/DATE/TEXTAREA */
    private String suggestFieldType;

    public ResultSyncColumnMeta() {
    }

    public ResultSyncColumnMeta(String name, String jdbcType, String suggestFieldType) {
        this.name = name;
        this.jdbcType = jdbcType;
        this.suggestFieldType = suggestFieldType;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getJdbcType() {
        return jdbcType;
    }

    public void setJdbcType(String jdbcType) {
        this.jdbcType = jdbcType;
    }

    public String getSuggestFieldType() {
        return suggestFieldType;
    }

    public void setSuggestFieldType(String suggestFieldType) {
        this.suggestFieldType = suggestFieldType;
    }
}
