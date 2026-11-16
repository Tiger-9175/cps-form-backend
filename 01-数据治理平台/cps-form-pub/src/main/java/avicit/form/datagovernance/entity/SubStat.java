package avicit.form.datagovernance.entity;

import java.io.Serializable;

/**
 * 统计子项实体（label + value 模式）
 * 用于 SchemaMonitor 模块各类分组统计图表
 *
 * @author datagovernance Team
 */
public class SubStat implements Serializable {

    private static final long serialVersionUID = 1L;

    private String label;
    private Long value;

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public Long getValue() { return value; }
    public void setValue(Long value) { this.value = value; }
}
