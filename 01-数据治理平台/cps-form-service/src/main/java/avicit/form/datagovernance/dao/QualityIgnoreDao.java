package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.QCIgnoreRule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 质量忽略规则数据访问接口
 * 用于管理数据质量检查中的忽略规则，对特定质量问题进行豁免处理
 */
@Mapper
public interface QualityIgnoreDao {

    List<QCIgnoreRule> findAllIgnoreRules();

    /**
     * 获取生效中的忽略规则（P1-8）。
     *
     * <p>供质量检查引擎使用：仅返回 {@code ENABLED = 1} 的规则。
     * 与 {@link #findAllIgnoreRules()} 的区别——后者面向管理页面，返回全部（含停用）。</p>
     *
     * @return 生效中的忽略规则
     */
    List<QCIgnoreRule> findEnabledIgnoreRules();

    /**
     * 启用/停用忽略规则（P1-8）。
     *
     * @param id       主键
     * @param enabled  1 启用 / 0 停用
     * @param updateBy 操作人
     * @return 影响行数
     */
    int updateEnabled(@Param("id") Long id,
                      @Param("enabled") Integer enabled,
                      @Param("updateBy") String updateBy);

    /**
     * 按主键删除忽略规则（P1-8，供管理页面使用）。
     *
     * @param id 主键
     * @return 影响行数
     */
    int deleteById(@Param("id") Long id);

    QCIgnoreRule findByCompositeKey(@Param("tableName") String tableName,
                                    @Param("columnName") String columnName,
                                    @Param("issueType") String issueType);

    void insertIgnoreRule(Map<String, Object> params);

    int deleteByCompositeKey(@Param("tableName") String tableName,
                             @Param("columnName") String columnName,
                             @Param("issueType") String issueType);
}
