package avicit.form.datagovernance.entity;

/**
 * 问题分布统计实体
 * 用于 SchemaMonitor 模块问题类型分布饼图
 *
 * @author datagovernance Team
 */
public class IssueDistribution {

    private String type;
    private String typeName;
    private Long count;
    private String color;

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getTypeName() { return typeName; }
    public void setTypeName(String typeName) { this.typeName = typeName; }

    public Long getCount() { return count; }
    public void setCount(Long count) { this.count = count; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
}
