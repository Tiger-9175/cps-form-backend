package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.QualityRule;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 质量检查规则数据访问接口
 * 用于管理数据质量检查规则的定义，包括规则的增删改查
 */
@Mapper
public interface QualityRuleDao {

    List<QualityRule> findAllRules();

    QualityRule findByRuleName(String ruleName);

    void insertRule(QualityRule rule);

    void updateRule(QualityRule rule);

    void deleteRule(Long id);

    /**
     * P0-2 幂等判断：同一数据元在同一表同一字段上是否已生成过同类规则。
     *
     * @param sourceRefId   数据元ID
     * @param tableFilter   表名
     * @param columnPattern 字段名
     * @param ruleType      规则类型
     * @return 已存在的规则数（>0 表示跳过生成）
     */
    int countDerivedRule(@org.apache.ibatis.annotations.Param("sourceRefId") Long sourceRefId,
                         @org.apache.ibatis.annotations.Param("tableFilter") String tableFilter,
                         @org.apache.ibatis.annotations.Param("columnPattern") String columnPattern,
                         @org.apache.ibatis.annotations.Param("ruleType") String ruleType);
}
