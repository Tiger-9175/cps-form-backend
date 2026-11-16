package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.ProfileMetricDef;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 画像指标定义数据访问接口
 * 用于管理数据画像（Data Profile）的指标定义，包括指标的增删改查及启用状态管理
 */
@Mapper
public interface ProfileMetricDefDao {

    /**
     * 查询所有画像指标定义
     * @return 指标定义列表
     */
    List<ProfileMetricDef> findAll();

    /**
     * 根据ID查询画像指标定义
     * @param id 指标ID
     * @return 指标定义信息
     */
    ProfileMetricDef findById(@Param("id") Long id);

    /**
     * 根据条件查询画像指标定义列表
     * @param metricType 指标类型
     * @param enabled 是否启用
     * @return 指标定义列表
     */
    List<ProfileMetricDef> findByConditions(@Param("metricType") String metricType, @Param("enabled") Integer enabled);

    /**
     * 查询所有启用的画像指标定义
     * @return 启用的指标定义列表
     */
    List<ProfileMetricDef> findAllEnabled();

    /**
     * 新增画像指标定义
     * @param entity 指标实体
     */
    void insert(ProfileMetricDef entity);

    /**
     * 更新画像指标定义
     * @param entity 指标实体
     */
    void update(ProfileMetricDef entity);

    /**
     * 删除画像指标定义
     * @param id 指标ID
     */
    void delete(@Param("id") Long id);

    /**
     * 切换指标启用状态
     * @param id 指标ID
     * @param enabled 启用状态（1-启用，0-禁用）
     */
    void toggleEnabled(@Param("id") Long id, @Param("enabled") Integer enabled);
}
