package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.ClassificationRule;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;

/**
 * 识别规则 DAO 接口 (CLASSIFICATION_RULE)
 */
@Mapper
public interface ClassificationRuleDao extends ClassificationRuleMapper {

    /** 查询所有规则 */
    List<ClassificationRule> findAll();

    /** 查询所有启用的规则，按优先级排序 */
    List<ClassificationRule> findAllEnabled();

    /** 根据ID查询 */
    ClassificationRule findById(Long id);

    /** 根据规则名称查询 */
    ClassificationRule findByName(String ruleName);

    /** 按类型查询规则 */
    List<ClassificationRule> findByType(String ruleType);

    /** 新增规则 */
    int insert(ClassificationRule rule);

    /** 更新规则 */
    int update(ClassificationRule rule);

    /** 删除规则 */
    int delete(Long id);

    /** 切换启用状态 */
    int toggleEnabled(Long id, String enabled);
}
