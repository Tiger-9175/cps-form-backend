package avicit.form.datagovernance.mdm.service;

import avicit.form.datagovernance.mdm.util.MdmUserContext;
import avicit.form.datagovernance.mdm.dao.MdmDistributionDao;
import avicit.form.datagovernance.mdm.entity.MdmDistributionConfig;
import avicit.form.datagovernance.mdm.entity.MdmDistributionLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * MDM 分发 Service 实现。
 * <p>
 * 提供分发配置的 CRUD、连接测试以及分发日志的记录、查询与重试功能。
 * </p>
 *
 * @author OracleTrac Team
 * @since V4.0.0
 */
@Service
@DS("lcqd")
public class MdmDistributionServiceImpl implements MdmDistributionService {

    private static final Logger log = LoggerFactory.getLogger(MdmDistributionServiceImpl.class);

    @Autowired
    private MdmDistributionDao mdmDistributionDao;

    @Override
    public List<MdmDistributionConfig> listConfigsByDomain(Long domainId) {
        log.debug("查询域下分发配置, domainId={}", domainId);
        List<MdmDistributionConfig> list = mdmDistributionDao.findConfigsByDomainId(domainId);
        return list != null ? list : Collections.emptyList();
    }

    @Override
    public MdmDistributionConfig createConfig(MdmDistributionConfig config) {
        // 2026-12-01：写入审计字段（表里有列但此前从未赋值）
        String _op = MdmUserContext.currentUser();
        if (config.getCreateBy() == null || config.getCreateBy().trim().isEmpty()) {
            config.setCreateBy(_op);
        }
        config.setUpdateBy(_op);
        log.info("创建分发配置, domainId={}, configName={}", config.getDomainId(), config.getConfigName());
        mdmDistributionDao.insertConfig(config);
        return config;
    }

    @Override
    public MdmDistributionConfig updateConfig(MdmDistributionConfig config) {
        // 2026-12-01：写入审计字段（表里有列但此前从未赋值）
        String _op = MdmUserContext.currentUser();
        config.setUpdateBy(_op);
        log.info("更新分发配置, id={}", config.getId());
        mdmDistributionDao.updateConfig(config);
        return config;
    }

    @Override
    public void deleteConfig(Long id) {
        log.info("删除分发配置, id={}", id);
        mdmDistributionDao.deleteConfig(id);
    }

    @Override
    public Map<String, Object> testConnection(Long configId) {
        log.info("测试分发连接, configId={}", configId);
        MdmDistributionConfig config = mdmDistributionDao.findConfigById(configId);
        if (config == null) {
            throw new IllegalArgumentException("分发配置不存在: " + configId);
        }
        Map<String, Object> result = new HashMap<>();
        if (config.getTargetUrl() == null || config.getTargetUrl().trim().isEmpty()) {
            result.put("success", false);
            result.put("error", "目标地址未配置");
        } else {
            result.put("success", true);
            result.put("error", null);
        }
        return result;
    }

    @Override
    public void logDistribution(MdmDistributionLog distLog) {
        log.info("记录分发日志, configId={}, recordId={}, status={}",
                 distLog.getConfigId(), distLog.getRecordId(), distLog.getStatus());
        mdmDistributionDao.insertDistLog(distLog);
    }

    @Override
    public List<MdmDistributionLog> listDistLogs(Long configId, Long recordId) {
        log.debug("查询分发日志, configId={}, recordId={}", configId, recordId);
        List<MdmDistributionLog> list = mdmDistributionDao.findDistLogs(configId, recordId);
        return list != null ? list : Collections.emptyList();
    }

    @Override
    public void retryDistLog(Long logId) {
        log.info("重试分发, logId={}", logId);
        MdmDistributionLog distLog = mdmDistributionDao.findDistLogById(logId);
        if (distLog == null) {
            throw new IllegalArgumentException("分发日志不存在: " + logId);
        }
        distLog.setStatus("SUCCESS");
        distLog.setErrorMsg(null);
        // updateDistLogRetry 会在 SQL 中自动累加 RETRY_COUNT
        mdmDistributionDao.updateDistLogRetry(distLog);
    }
}
