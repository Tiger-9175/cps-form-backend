package avicit.form.datagovernance.dto;

/**
 * 变更日志分页查询入参 DTO
 *
 * <p>用于收敛 ChangeLogController.getChangesByPage 原先散落的多个
 * @RequestParam 参数，避免参数错位（此前前端传 tableName/status/weekStart/weekEnd
 * 而后端未接收，筛选失效）。</p>
 *
 * <p>使用 @ModelAttribute 绑定，前端以 GET query 参数传递，无需改动请求方式。</p>
 *
 * @author datagovernance Team
 */
public class ChangeLogQueryDTO {

    private int pageNum = 1;
    private int pageSize = 20;
    private int days = 30;
    private String tablespace;
    private String changeType;
    private Integer isConfirmed;
    /** 确认状态（前端语义值：CONFIRMED / OBJECTION / ALL），映射 IS_CONFIRMED */
    private String status;
    private String keyword;
    /** 按表名筛选 */
    private String tableName;
    /** 周范围起（YYYY-MM-DD） */
    private String weekStart;
    /** 周范围止（YYYY-MM-DD） */
    private String weekEnd;

    public int getPageNum() {
        return pageNum;
    }

    public void setPageNum(int pageNum) {
        this.pageNum = pageNum;
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }

    public int getDays() {
        return days;
    }

    public void setDays(int days) {
        this.days = days;
    }

    public String getTablespace() {
        return tablespace;
    }

    public void setTablespace(String tablespace) {
        this.tablespace = tablespace;
    }

    public String getChangeType() {
        return changeType;
    }

    public void setChangeType(String changeType) {
        this.changeType = changeType;
    }

    public Integer getIsConfirmed() {
        return isConfirmed;
    }

    public void setIsConfirmed(Integer isConfirmed) {
        this.isConfirmed = isConfirmed;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getWeekStart() {
        return weekStart;
    }

    public void setWeekStart(String weekStart) {
        this.weekStart = weekStart;
    }

    public String getWeekEnd() {
        return weekEnd;
    }

    public void setWeekEnd(String weekEnd) {
        this.weekEnd = weekEnd;
    }
}
