package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.DataApiConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * API 配置数据访问接口
 *
 * <p>P2 整改：insert/update 方法从 Map 入参改为 Entity 入参，
 * 消除 Map 滥用。findPage/countPage 保留 Map 入参（动态查询条件）。</p>
 */
@Mapper
public interface DataApiConfigDao extends DataApiConfigMapper {

    /**
     * 新增 API 配置（P2：从 Map 改为 Entity 入参）
     */
    int insert(DataApiConfig config);

    /**
     * 更新 API 配置（P2：从 Map 改为 Entity 入参）
     */
    void update(DataApiConfig config);

    /**
     * 根据 ID 查询 API 配置详情
     */
    DataApiConfig findById(@Param("id") Long id);

    /**
     * 根据 API 路径查询已发布的 API 配置
     */
    DataApiConfig findByPath(@Param("apiPath") String apiPath);

    /**
     * 分页查询 API 配置列表（支持 status/keyword/creator 筛选）
     */
    List<DataApiConfig> findPage(Map<String, Object> queryParams);

    /**
     * 统计分页查询总数
     */
    int countPage(Map<String, Object> queryParams);

    /**
     * 根据创建人查询 API 列表
     */
    List<DataApiConfig> findByCreator(@Param("creator") String creator);

    /**
     * 更新 API 状态
     */
    void updateStatus(@Param("id") Long id, @Param("status") String status, @Param("approver") String approver);

    /**
     * 更新发布信息
     */
    void updatePublishInfo(@Param("id") Long id, @Param("status") String status);

    /**
     * 查询所有已发布的 API（缓存预热用）
     */
    List<DataApiConfig> findAllPublished();

    /**
     * 删除 API 配置（物理删除，仅 DRAFT 状态可操作，由 Service 层校验）
     */
    void delete(@Param("id") Long id);
}
