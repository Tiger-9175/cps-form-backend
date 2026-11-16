package avicit.form.resultshare.dto;

import avicit.form.resultshare.entity.ResultRecord;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 成果记录响应。
 *
 * <p>{@code values} 为动态字段值：key = fieldKey，单值为字符串、多值为数组
 * （与 02-架构设计 §7.2 的 {@code valuesMap} 结构一致）。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class ResultRecordResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long categoryId;
    private String categoryCode;
    private String resultCode;
    private String resultName;
    private String yearNo;
    private String ownerUser;
    private String ownerOrg;
    private String tagsText;
    private String status;
    private String delFlag;
    private String publishTime;
    private String createTime;
    private String updateTime;

    /** 动态字段值：fieldKey -> 值（单值 String / 多值 List） */
    private Map<String, Object> values = new LinkedHashMap<String, Object>();

    /**
     * 由实体构造响应（不含 values，values 由 Service 依字段定义回填）。
     */
    public static ResultRecordResponse from(ResultRecord e) {
        if (e == null) {
            return null;
        }
        ResultRecordResponse r = new ResultRecordResponse();
        r.id = e.getId();
        r.categoryId = e.getCategoryId();
        r.categoryCode = e.getCategoryCode();
        r.resultCode = e.getResultCode();
        r.resultName = e.getResultName();
        r.yearNo = e.getYearNo();
        r.ownerUser = e.getOwnerUser();
        r.ownerOrg = e.getOwnerOrg();
        r.tagsText = e.getTagsText();
        r.status = e.getStatus();
        r.delFlag = e.getDelFlag();
        r.publishTime = e.getPublishTime();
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

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryCode() {
        return categoryCode;
    }

    public void setCategoryCode(String categoryCode) {
        this.categoryCode = categoryCode;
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

    public String getYearNo() {
        return yearNo;
    }

    public void setYearNo(String yearNo) {
        this.yearNo = yearNo;
    }

    public String getOwnerUser() {
        return ownerUser;
    }

    public void setOwnerUser(String ownerUser) {
        this.ownerUser = ownerUser;
    }

    public String getOwnerOrg() {
        return ownerOrg;
    }

    public void setOwnerOrg(String ownerOrg) {
        this.ownerOrg = ownerOrg;
    }

    public String getTagsText() {
        return tagsText;
    }

    public void setTagsText(String tagsText) {
        this.tagsText = tagsText;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDelFlag() {
        return delFlag;
    }

    public void setDelFlag(String delFlag) {
        this.delFlag = delFlag;
    }

    public String getPublishTime() {
        return publishTime;
    }

    public void setPublishTime(String publishTime) {
        this.publishTime = publishTime;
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

    public Map<String, Object> getValues() {
        return values;
    }

    public void setValues(Map<String, Object> values) {
        this.values = values;
    }
}
