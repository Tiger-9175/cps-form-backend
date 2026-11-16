package avicit.form.datagovernance.entity;

import java.io.Serializable;

/**
 * 实体类泛型基类
 *
 * <p>抽象所有实体类的公共字段：主键、审计字段（创建/更新时间与操作人）。
 * 子类只需声明业务字段，减少重复代码。</p>
 *
 * <h3>字段映射约定</h3>
 * <ul>
 *   <li>Java 驼峰 ↔ 数据库大写下划线（由 MyBatis map-underscore-to-camel-case 映射）</li>
 *   <li>时间字段统一用 String（与项目现有风格一致，格式 yyyy-MM-dd HH:mm:ss）</li>
 *   <li>主键统一 Long，由 Oracle 序列生成</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public abstract class BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 ID（Oracle 序列生成） */
    private Long id;

    /** 创建时间（yyyy-MM-dd HH:mm:ss） */
    private String createTime;

    /** 更新时间（yyyy-MM-dd HH:mm:ss） */
    private String updateTime;

    /** 创建人 */
    private String createBy;

    /** 更新人 */
    private String updateBy;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getCreateBy() {
        return createBy;
    }

    public void setCreateBy(String createBy) {
        this.createBy = createBy;
    }

    public String getUpdateBy() {
        return updateBy;
    }

    public void setUpdateBy(String updateBy) {
        this.updateBy = updateBy;
    }
}
