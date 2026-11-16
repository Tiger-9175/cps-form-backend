package avicit.form.resultshare.dto;

import avicit.form.resultshare.entity.ResultDictItem;

import java.io.Serializable;

/**
 * 字典项响应。前端 {@code SELECT}/{@code MULTI_SELECT} 下拉的选项来源之一
 * （{@code OPTIONS_SOURCE=DICT}）。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class ResultDictItemResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String dictCode;
    private String itemValue;
    private String itemLabel;
    private Long sortNo;
    private String status;
    private String createTime;
    private String updateTime;

    /**
     * 由实体构造响应。
     *
     * @param e 实体
     * @return 响应对象；入参为 null 时返回 null
     */
    public static ResultDictItemResponse from(ResultDictItem e) {
        if (e == null) {
            return null;
        }
        ResultDictItemResponse r = new ResultDictItemResponse();
        r.id = e.getId();
        r.dictCode = e.getDictCode();
        r.itemValue = e.getItemValue();
        r.itemLabel = e.getItemLabel();
        r.sortNo = e.getSortNo();
        r.status = e.getStatus();
        r.createTime = e.getCreateTime();
        r.updateTime = e.getUpdateTime();
        return r;
    }

    /**
     * 便捷构造（供 {@code STATIC} 选项与字典项统一成同一响应结构）。
     *
     * @param value 值
     * @param label 显示名
     * @return 响应对象
     */
    public static ResultDictItemResponse of(String value, String label) {
        ResultDictItemResponse r = new ResultDictItemResponse();
        r.itemValue = value;
        r.itemLabel = label;
        r.status = "ENABLED";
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

    public String getItemValue() {
        return itemValue;
    }

    public void setItemValue(String itemValue) {
        this.itemValue = itemValue;
    }

    public String getItemLabel() {
        return itemLabel;
    }

    public void setItemLabel(String itemLabel) {
        this.itemLabel = itemLabel;
    }

    public Long getSortNo() {
        return sortNo;
    }

    public void setSortNo(Long sortNo) {
        this.sortNo = sortNo;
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
