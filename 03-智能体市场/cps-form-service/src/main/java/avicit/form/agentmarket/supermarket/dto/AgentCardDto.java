package avicit.form.agentmarket.supermarket.dto;

/**
 * 智能体卡片（前端展示用，不含任何运维字段）。
 */
public class AgentCardDto {

    /** 与原生目录共用 DG_AGENT.ID，启动仍只按 code 查找已发布应用。 */
    private Long id;
    private long useCount;
    private double rating;
    private long ratingCount;
    private long reviewCount;
    private boolean monitorEnabled;
    private String code;
    private String name;
    private String category;
    private String description;
    private String icon;
    private Integer sortNo;

    /** 展示模式：direct=直接打开，login=普通登录，sso=免密登录。 */
    private String mode;

    private boolean noticeEnabled = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public long getUseCount() { return useCount; }
    public void setUseCount(long useCount) { this.useCount = useCount; }
    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }
    public long getRatingCount() { return ratingCount; }
    public void setRatingCount(long ratingCount) { this.ratingCount = ratingCount; }
    public long getReviewCount() { return reviewCount; }
    public void setReviewCount(long reviewCount) { this.reviewCount = reviewCount; }
    public boolean isMonitorEnabled() { return monitorEnabled; }
    public void setMonitorEnabled(boolean monitorEnabled) { this.monitorEnabled = monitorEnabled; }

    public boolean isNoticeEnabled() { return noticeEnabled; }
    public void setNoticeEnabled(boolean noticeEnabled) { this.noticeEnabled = noticeEnabled; }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public Integer getSortNo() {
        return sortNo;
    }

    public void setSortNo(Integer sortNo) {
        this.sortNo = sortNo;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }
}
