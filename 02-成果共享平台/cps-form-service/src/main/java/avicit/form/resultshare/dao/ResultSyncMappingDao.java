package avicit.form.resultshare.dao;

import avicit.form.resultshare.entity.ResultSyncMapping;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * ResultSyncMapping 自定义查询入口（XML namespace 指向本接口）。
 * <p>业务层请注入本 Dao，而不是 ResultSyncMappingMapper —— 语句绑定在 Dao 的命名空间上。</p>
 */
public interface ResultSyncMappingDao extends ResultSyncMappingMapper {

    /**
     * 按配置取全部映射，按 SORT_NO 升序。
     *
     * @param configId 同步配置主键
     * @return 映射列表（可能为空）
     */
    List<ResultSyncMapping> selectByConfigId(@Param("configId") Long configId);

    /**
     * 删除某配置下的全部映射（整条配置删除 / 全量重存时使用）。
     *
     * @param configId 同步配置主键
     * @return 影响行数
     */
    int deleteByConfigId(@Param("configId") Long configId);
}
