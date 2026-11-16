package avicit.form.resultshare.entity;

/**
 * 成果概览预聚合快照（表 RS_STAT_SNAPSHOT）。
 *
 * <p>一行 = 某批次 × 某视角 × 某区块 × 某维度 × 某指标。
 * 驾驶舱不做实时聚合，一次查询把整批取回即可渲染全页。</p>
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
public class ResultStatSnapshot extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 批次号 yyyyMMddHHmmss，同一次刷新共享 */
    private String snapshotNo;

    /** 视角：BUSINESS / ADMIN */
    private String perspective;

    /** 区块：KPI / DIST_CATEGORY / DIST_YEAR / DIST_ORG / DIST_OWNER / TREND / QUALITY / SOURCE_MIX */
    private String blockCode;

    /** 维度键 */
    private String dimKey;

    /** 维度展示名 */
    private String dimLabel;

    /** 指标：TOTAL / NEW_YEAR / CAT_CNT / ORG_CNT / ATT_CNT / PENDING_PUB / PENDING_FILL / FILLED / CUM */
    private String metricCode;

    /** 指标数值 */
    private java.math.BigDecimal metricValueNum;

    /** 指标文本（非数值型指标用） */
    private String metricValueText;

    /** 扩展属性：分类区块存 LEAF / SELF */
    private String extAttr;

    private Long sortNo;

    public String getSnapshotNo() {
        return snapshotNo;
    }

    public void setSnapshotNo(String snapshotNo) {
        this.snapshotNo = snapshotNo;
    }

    public String getPerspective() {
        return perspective;
    }

    public void setPerspective(String perspective) {
        this.perspective = perspective;
    }

    public String getBlockCode() {
        return blockCode;
    }

    public void setBlockCode(String blockCode) {
        this.blockCode = blockCode;
    }

    public String getDimKey() {
        return dimKey;
    }

    public void setDimKey(String dimKey) {
        this.dimKey = dimKey;
    }

    public String getDimLabel() {
        return dimLabel;
    }

    public void setDimLabel(String dimLabel) {
        this.dimLabel = dimLabel;
    }

    public String getMetricCode() {
        return metricCode;
    }

    public void setMetricCode(String metricCode) {
        this.metricCode = metricCode;
    }

    public java.math.BigDecimal getMetricValueNum() {
        return metricValueNum;
    }

    public void setMetricValueNum(java.math.BigDecimal metricValueNum) {
        this.metricValueNum = metricValueNum;
    }

    public String getMetricValueText() {
        return metricValueText;
    }

    public void setMetricValueText(String metricValueText) {
        this.metricValueText = metricValueText;
    }

    public String getExtAttr() {
        return extAttr;
    }

    public void setExtAttr(String extAttr) {
        this.extAttr = extAttr;
    }

    public Long getSortNo() {
        return sortNo;
    }

    public void setSortNo(Long sortNo) {
        this.sortNo = sortNo;
    }
}
