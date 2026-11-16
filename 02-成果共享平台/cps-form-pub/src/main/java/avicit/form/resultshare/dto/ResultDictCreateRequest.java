package avicit.form.resultshare.dto;

import avicit.form.resultshare.entity.ResultDict;
import org.springframework.beans.BeanUtils;

import java.io.Serializable;

/**
 * 新增字典请求（POST /api/form/result-dict）。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class ResultDictCreateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 字典编码（唯一，创建后不可改） */
    private String dictCode;

    /** 字典名称 */
    private String dictName;

    private String remark;

    /** ENABLED / DISABLED */
    private String status;

    public ResultDict toEntity() {
        ResultDict e = new ResultDict();
        BeanUtils.copyProperties(this, e);
        return e;
    }

    public String getDictCode() {
        return dictCode;
    }

    public void setDictCode(String dictCode) {
        this.dictCode = dictCode;
    }

    public String getDictName() {
        return dictName;
    }

    public void setDictName(String dictName) {
        this.dictName = dictName;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
