package avicit.form.datagovernance.mdm.service;

import avicit.form.datagovernance.mdm.entity.MdmDistributionConfig;
import avicit.form.datagovernance.mdm.entity.MdmDistributionLog;

import java.util.List;
import java.util.Map;

/**
 * MDM 分发 Service 接口。
 * <p>
 * 负责主数据分发配置的 CRUD、连接测试以及分发日志的记录、查询与重试。
 * </p>
 *
 * @author OracleTrac Team
 * @since V4.0.0
 */
public interface MdmDistributionService {

    /**
     * 根据域ID查询分发配置列表。
     *
     * @param domainId 域ID
     * @return 分发配置列表
     */
    List<MdmDistributionConfig> listConfigsByDomain(Long domainId);

    /**
     * 创建分发配置。
     *
     * @param config 分发配置实体
     * @return 创建后的配置
     */
    MdmDistributionConfig createConfig(MdmDistributionConfig config);

    /**
     * 更新分发配置。
     *
     * @param config 分发配置实体
     * @return 更新后的配置
     */
    MdmDistributionConfig updateConfig(MdmDistributionConfig config);

    /**
     * 删除分发配置。
     *
     * @param id 配置ID
     */
    void deleteConfig(Long id);

    /**
     * 测试分发目标连接。
     *
     * @param configId 分发配置ID
     * @return 测试结果，包含 success 与 error 字段
     */
    Map<String, Object> testConnection(Long configId);

    /**
     * 记录分发日志。
     *
     * @param log 分发日志实体
     */
    void logDistribution(MdmDistributionLog log);

    /**
     * 根据配置ID或记录ID查询分发日志。
     *
     * @param configId 分发配置ID（可选）
     * @param recordId 记录ID（可选）
     * @return 分发日志列表
     */
    List<MdmDistributionLog> listDistLogs(Long configId, Long recordId);

    /**
     * 重试分发日志（重置状态为 SUCCESS 并累加重试次数）。
     *
     * @param logId 分发日志ID
     */
    void retryDistLog(Long logId);
}
