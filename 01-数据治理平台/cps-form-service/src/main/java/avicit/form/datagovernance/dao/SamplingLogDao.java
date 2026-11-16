package avicit.form.datagovernance.dao;


import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

/**
 * 抽样检查日志数据访问接口
 * 对应SAMPLING_CHECK_LOG表，记录定时抽样检查的置信度变化
 */
@Mapper
public interface SamplingLogDao {

    /**
     * 根据条件查询抽样检查日志列表
     * @param params 查询参数
     * @return 抽样日志列表
     */
    List<Map<String, Object>> selectList(Map<String, Object> params);

    /**
     * 插入抽样检查日志记录
     * @param record 抽样日志参数
     */
    void insert(Map<String, Object> record);
}
