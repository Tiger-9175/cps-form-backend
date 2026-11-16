package avicit.form.agentmarket.entity;

import java.io.Serializable;
import java.util.Date;

/**
 * 智能体标签（分类）实体（对应表 DG_AGENT_TAG）
 *
 * <p>标签字典由管理员在「我的智能体」中维护，注册智能体时从标签中选择分类，
 * 市场端按标签筛选、详情页展示分类标签。</p>
 *
 * @author agentmarket Team
 * @since 2026-10-22
 */
public class AgentTag implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 标签/分类名称 */
    private String tagName;

    /** 排序值（升序展示） */
    private Integer sort;

    /** 创建时间 */
    private Date createTime;

    /** 引用该标签的智能体数量（查询统计，不持久化） */
    private Long agentCount;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTagName() { return tagName; }
    public void setTagName(String tagName) { this.tagName = tagName; }

    public Integer getSort() { return sort; }
    public void setSort(Integer sort) { this.sort = sort; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public Long getAgentCount() { return agentCount; }
    public void setAgentCount(Long agentCount) { this.agentCount = agentCount; }
}
