package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.entity.ClassificationRule;

import java.util.List;

/**
 * 分类识别规则 Service 接口
 *
 * <p>继承 {@link IService}，自动获得通用 CRUD 契约；
 * 另定义识别规则特有业务方法。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public interface IClassificationRuleService extends IService<ClassificationRule> {

    /**
     * 查询所有规则
     *
     * @return 规则列表
     */
    List<ClassificationRule> findAll();

    /**
     * 查询所有启用的规则
     *
     * @return 已启用规则列表
     */
    List<ClassificationRule> findAllEnabled();

    /**
     * 根据主键 ID 查询
     *
     * @param id 主键
     * @return 规则对象，不存在时返回 null
     */
    ClassificationRule findById(Long id);

    /**
     * 根据规则名称查询（用于唯一性校验）
     *
     * @param ruleName 规则名称
     * @return 规则对象，不存在时返回 null
     */
    ClassificationRule findByName(String ruleName);

    /**
     * 新增规则
     *
     * @param rule 规则实体
     */
    void insert(ClassificationRule rule);

    /**
     * 更新规则
     *
     * @param rule 规则实体
     */
    void update(ClassificationRule rule);

    /**
     * 根据主键删除规则
     *
     * @param id 主键
     */
    void delete(Long id);

    /**
     * 切换启用状态（Y/N 互转）
     *
     * @param id 主键
     */
    void toggleEnabled(Long id);
}
