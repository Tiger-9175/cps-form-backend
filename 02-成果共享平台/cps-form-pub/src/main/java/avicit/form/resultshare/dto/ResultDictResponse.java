package avicit.form.resultshare.dto;

import avicit.form.resultshare.entity.ResultDict;

import java.io.Serializable;

/**
 * 字典响应。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class ResultDictResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String dictCode;
    private String dictName;
    private String remark;
    private String status;
    private String createTime;
    private String updateTime;

    /**
     * 由实体构造响应。
     *
     * @param e 实体
     * @return 响应对象；入参为 null 时返回 null
     */
    public static ResultDictResponse from(ResultDict e) {
        if (e == null) {
            return null;
        }
        ResultDictResponse r = new ResultDictResponse();
        r.id = e.getId();
        r.dictCode = e.getDictCode();
        r.dictName = e.getDictName();
        r.remark = e.getRemark();
        r.status = e.getStatus();
        r.createTime = e.getCreateTime();
        r.updateTime = e.getUpdateTime();
        return r;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(String updateTime) {
        this.updateTime = updateTime;
    }
}
