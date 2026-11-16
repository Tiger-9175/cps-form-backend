package avicit.form.resultshare.entity;

import avicit.form.resultshare.entity.BaseEntity;

/**
 * ResultRecord —— 对应表 RESULT_RECORD（列注释取自库内 COMMENT）
 *
 * <p>主键 / 创建时间 / 更新时间 / 创建人 / 更新人 继承自 {@link BaseEntity}。</p>
 */
public class ResultRecord extends BaseEntity {

    private static final long serialVersionUID = 1L;

    private Long categoryId;

    /** 分类冗余码（免 join） */
    private String categoryCode;

    /** 冗余列：成果编号（高频检索，走索引） */
    private String resultCode;

    /** 冗余列：成果名称（高频检索） */
    private String resultName;

    /** 冗余列：年度（高频筛选） */
    private String yearNo;

    /** 冗余列：负责人 */
    private String ownerUser;

    /** 冗余列：主承单位 */
    private String ownerOrg;

    /** 冗余列：标签聚合（空格分隔） */
    private String tagsText;

    /** 所有 is_searchable 字段值的聚合列，供全局 LIKE 检索（避免跨 EAV join） */
    private String searchText;

    /** DRAFT/PUBLISHED/UNPUBLISHED（business 端仅见 PUBLISHED，P1-05） */
    private String status;

    /** 软删除标记：0 正常 / 1 已删（回收站） */
    private String delFlag;

    private String publishTime;

    /** 源侧主键（同步写入）；人工录入为 NULL */
    private String externalId;

    /** 源行指纹 MD5；无变化则跳过更新 */
    private String externalHash;

    /** 最后一次被同步写入的时间 */
    private String syncTime;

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

    public String getSearchText() {
        return searchText;
    }

    public void setSearchText(String searchText) {
        this.searchText = searchText;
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

    public String getExternalId() {
        return externalId;
    }

    public void setExternalId(String externalId) {
        this.externalId = externalId;
    }

    public String getExternalHash() {
        return externalHash;
    }

    public void setExternalHash(String externalHash) {
        this.externalHash = externalHash;
    }

    public String getSyncTime() {
        return syncTime;
    }

    public void setSyncTime(String syncTime) {
        this.syncTime = syncTime;
    }

}
