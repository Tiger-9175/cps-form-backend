package avicit.form.datagovernance.dao;


import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

/**
 * 人工审查记录数据访问接口
 * 对应REVIEW_RECORD表，记录低置信度关系的人工审查结果
 */
@Mapper
public interface ReviewRecordDao {

    /**
     * 根据条件查询人工审查记录列表
     * @param params 查询参数
     * @return 审查记录列表
     */
    List<Map<String, Object>> selectList(Map<String, Object> params);
}
