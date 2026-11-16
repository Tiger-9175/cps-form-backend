package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.ApiKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * API Key 数据访问接口
 */
@Mapper
public interface ApiKeyDao {

    /**
     * 插入新 API Key
     */
    void insert(Map<String, Object> params);

    /**
     * 通过 Key 值查找
     */
    ApiKey findByKeyValue(@Param("keyValue") String keyValue);

    /**
     * 通过 ID 查找
     */
    ApiKey findById(@Param("id") Long id);

    /**
     * 查询申请人某 API 的活跃 Key
     */
    ApiKey findActiveByApplicantAndApi(@Param("apiId") Long apiId, @Param("applicantId") String applicantId);

    /**
     * 查询申请人的所有 Key（含关联的 API 信息）
     */
    List<ApiKey> findByApplicant(@Param("applicantId") String applicantId);

    /**
     * 更新 Key 状态
     */
    void updateStatus(@Param("id") Long id, @Param("status") String status);

    /**
     * 更新最后使用时间 + 调用次数
     */
    void updateLastUsed(@Param("id") Long id);
}
