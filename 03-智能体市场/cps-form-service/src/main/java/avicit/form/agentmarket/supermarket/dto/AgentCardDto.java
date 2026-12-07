package avicit.form.agentmarket.supermarket.dto;

/**
 * 智能体卡片（前端展示用，不含任何运维字段）。
 */
public class AgentCardDto {

    private String code;
    private String name;
    private String category;
    private String description;
    private String icon;
    private int sortNo;

    /** 展示模式：direct=直接打开，login=普通登录，sso=免密登录。 */
    private String mode;

    private boolean noticeEnabled = true;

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

    public int getSortNo() {
        return sortNo;
    }

    public void setSortNo(int sortNo) {
        this.sortNo = sortNo;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }
}
