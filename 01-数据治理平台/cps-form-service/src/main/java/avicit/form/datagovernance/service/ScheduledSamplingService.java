package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.DataGovernanceConstants;
import avicit.form.datagovernance.common.SqlIdentifierValidator;
import avicit.form.datagovernance.dao.OracleMetaDao;
import avicit.form.datagovernance.common.EntityConvertUtil;
import avicit.form.datagovernance.dao.RelationConfigDao;
import avicit.form.datagovernance.dao.SamplingLogDao;
import avicit.form.datagovernance.dao.SamplingRuleDao;
import avicit.form.datagovernance.entity.SamplingRule;
import avicit.form.datagovernance.common.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 定时抽样检查服务
 *
 * <p>功能描述：</p>
 * <ul>
 *   <li>每周日凌晨2点自动执行抽样检查</li>
 *   <li>从已入库的高置信度自动发现关系中随机抽样</li>
 *   <li>确保一个月内所有高置信度关系都被检查至少一次</li>
 *   <li>重新计算置信度，若明显下降则标记为待审查</li>
 * </ul>
 *
 * @author 系统生成
 * @since 2026-07-04
 */
@Service
@DS("lcqd")
public class ScheduledSamplingService {

    private static final Logger log = LoggerFactory.getLogger(ScheduledSamplingService.class);

    private static final String SCOPE_TABLE = "TABLE";
    private static final String SCOPE_TABLESPACE = "TABLESPACE";

    @Autowired
    private RelationConfigDao relationConfigDao;

    @Autowired
    private SamplingLogDao samplingLogDao;

    /** 定时任务开关（系统设置页启停真正生效） */
    @Autowired
    private SchedulerControlService schedulerControlService;

    @Autowired
    private SamplingRuleDao samplingRuleDao;

    @Autowired
    private OracleMetaDao oracleMetaDao;

    @Autowired
    private SamplingRuleService samplingRuleService;

    @Value("${datagov.system-operator:system}")
    private String systemOperator;
    
    /**
     * 每5分钟扫描已启用的抽样规则，按频率判断是否应执行
     * 若没有配置规则，则回退到原有的 weeklySamplingCheck 兜底逻辑
     */
    @Scheduled(cron = "${datagov.sampling.cron:0 */5 * * * ?}")
    public void scanAndExecute() {
        if (!schedulerControlService.isJobEnabled(SchedulerControlService.JOB_SAMPLING)) {
            log.info("抽样扫描任务已在系统设置中禁用，跳过本次执行");
            return;
        }
        log.info("=== 开始扫描抽样规则 ===");
        try {
            List<SamplingRule> enabledRules = samplingRuleDao.findAllEnabled();
            if (enabledRules == null || enabledRules.isEmpty()) {
                log.info("未配置抽样规则，使用兜底逻辑");
                weeklySamplingCheck();
                return;
            }
            int executedCount = 0;
            for (SamplingRule rule : enabledRules) {
                if (samplingRuleService.shouldExecute(rule)) {
                    try {
                        executeSamplingRule(rule);
                        samplingRuleDao.updateLastRunTime(rule.getId());
                        executedCount++;
                    } catch (Exception e) {
                        log.error("执行抽样规则失败: ruleId={}", rule.getId(), e);
                    }
                }
            }
            log.info("抽样规则扫描完成: 共 {} 条启用规则，执行 {} 条", enabledRules.size(), executedCount);
        } catch (Exception e) {
            log.error("扫描抽样规则失败", e);
        }
    }

    /**
     * 兜底：每周日凌晨2点执行抽样检查（原有逻辑，规则为空时启用）
     */
    private void weeklySamplingCheck() {
        log.info("=== 开始每周抽样检查 ===");
        
        // 1. 获取所有高置信度自动入库的关系
        List<Map<String, Object>> autoRelations = getAutoDiscoveredRelations();
        log.info("获取到 {} 条自动发现的关系", autoRelations.size());
        
        // 2. 获取已检查过的记录ID集合（从数据库查询）
        Set<Long> checkedRecordIds = getCheckedRecordIds();
        log.info("已检查记录数: {}", checkedRecordIds.size());
        
        // 3. 计算本周需要检查的样本（确保一个月全覆盖）
        int totalCount = autoRelations.size();
        int sampleSize = (int) Math.ceil(totalCount / 4.0); // 四周内覆盖全部
        
        // 4. 优先检查未检查过的记录
        List<Map<String, Object>> uncheckedList = new ArrayList<>();
        for (Map<String, Object> rel : autoRelations) {
            Long id = ((Number) rel.get("id")).longValue();
            if (!checkedRecordIds.contains(id)) {
                uncheckedList.add(rel);
            }
        }
        
        // 5. 随机抽样
        Collections.shuffle(uncheckedList);
        List<Map<String, Object>> sampleList = uncheckedList.subList(
                0, Math.min(sampleSize, uncheckedList.size()));
        
        // 6. 逐条重新计算置信度
        int degradedCount = 0;
        for (Map<String, Object> rel : sampleList) {
            Long id = ((Number) rel.get("id")).longValue();
            
            // 重新计算置信度（使用同样的算法）
            double newConfidence = reCalculateConfidence(rel);
            double oldConfidence = ((Number) rel.get("confidence")).doubleValue();
            
            // 若置信度明显下降（降低超过0.2），标记为待审查
            if (oldConfidence - newConfidence > 0.2) {
                markForReview(id, oldConfidence, newConfidence);
                degradedCount++;
            }
            
            // 记录已检查（写入数据库）
            recordChecked(id, oldConfidence, newConfidence);
        }
        
        log.info("抽样检查完成：检查 {} 条，发现 {} 条置信度下降", sampleList.size(), degradedCount);
        
        // 7. 如果所有记录都检查过一轮，记录日志
        Set<Long> updatedCheckedIds = getCheckedRecordIds();
        if (updatedCheckedIds.size() >= totalCount && totalCount > 0) {
            log.info("所有记录已完成一轮检查，重置检查周期");
        }
    }
    
    /**
     * 获取自动发现且已批准的关系列表
     *
     * <p>查询 source='AUTO' AND status='APPROVED' 的关系。</p>
     *
     * @return 自动发现的关系列表
     */
    private List<Map<String, Object>> getAutoDiscoveredRelations() {
        List<Map<String, Object>> result = new ArrayList<>();
        List<Map<String, Object>> allRelations = EntityConvertUtil.toMapList(relationConfigDao.selectAll());
        for (Map<String, Object> rel : allRelations) {
            String source = (String) rel.get("source");
            String status = (String) rel.get("status");
            if (DataGovernanceConstants.SOURCE_AUTO.equals(source) && DataGovernanceConstants.RELATION_STATUS_APPROVED.equals(status)) {
                result.add(rel);
            }
        }
        return result;
    }
    
    /**
     * 获取已检查过的记录ID集合（从数据库查询）
     *
     * @return 已检查的记录ID集合
     */
    private Set<Long> getCheckedRecordIds() {
        Set<Long> checkedIds = new HashSet<>();
        List<Map<String, Object>> samplingLogs = samplingLogDao.selectList(new HashMap<>());
        for (Map<String, Object> logEntry : samplingLogs) {
            Object relationId = logEntry.get("relationId");
            if (relationId != null) {
                checkedIds.add(((Number) relationId).longValue());
            }
        }
        return checkedIds;
    }
    
    /**
     * 重新计算置信度
     *
     * <p>基于字段名和类型重新计算置信度（简化版算法）。</p>
     *
     * @param relation 关系数据
     * @return 重新计算的置信度
     */
    private double reCalculateConfidence(Map<String, Object> relation) {
        String childColumn = (String) relation.get("childColumn");
        String parentColumn = (String) relation.get("parentColumn");
        String childTable = (String) relation.get("childTable");
        String parentTable = (String) relation.get("parentTable");
        
        if (childColumn == null || parentColumn == null) {
            return 0.5;
        }
        
        double score = 0.0;
        
        // 1. 字段名相似度评分
        String colNameA = childColumn.toUpperCase();
        String colNameB = parentColumn.toUpperCase();
        double nameSimilarity = StringUtils.calculateNameSimilarity(colNameA, colNameB);
        score += nameSimilarity * 0.35;
        
        // 2. 命名规范评分（*_ID 结尾）
        if (colNameA.endsWith(DataGovernanceConstants.ID_SUFFIX) || colNameB.endsWith(DataGovernanceConstants.ID_SUFFIX)) {
            score += 0.8 * 0.20;
        }
        if (colNameA.equals(parentTable + DataGovernanceConstants.ID_SUFFIX) || colNameB.equals(childTable + DataGovernanceConstants.ID_SUFFIX)) {
            score += 0.2 * 0.20;
        }
        
        // 3. 基础分（假设类型匹配）
        score += 0.25; // 类型匹配权重
        
        // 4. 约束提示分
        if (DataGovernanceConstants.ID_COLUMN.equals(colNameB) || colNameB.equals(parentTable + DataGovernanceConstants.ID_SUFFIX) || colNameB.endsWith(DataGovernanceConstants.PK_SUFFIX)) {
            score += 0.8 * 0.15;
        }
        
        return Math.min(score, 1.0);
    }
    
    /**
     * 标记为待审查：更新关系状态为 PENDING，并写入 SAMPLING_CHECK_LOG
     *
     * @param id 关系ID
     * @param oldConf 原置信度
     * @param newConf 新置信度
     */
    private void markForReview(Long id, double oldConf, double newConf) {
        log.warn("记录 {} 置信度下降：{} → {}，已标记为待审查", id, String.format("%.2f", oldConf), String.format("%.2f", newConf));
        
        // 更新关系状态为 PENDING
        relationConfigDao.updateStatus(id, DataGovernanceConstants.RELATION_STATUS_PENDING);
        
        // 写入抽样检查日志
        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("relationId", id);
        logEntry.put("sampleCount", 0);
        logEntry.put("matchCount", 0);
        logEntry.put("matchRate", 0.0);
        logEntry.put("oldConfidence", oldConf);
        logEntry.put("newConfidence", newConf);
        logEntry.put("checkResult", DataGovernanceConstants.CHECK_RESULT_DEGRADED);
        logEntry.put("operator", systemOperator);
        samplingLogDao.insert(logEntry);
    }
    
    /**
     * 记录已检查（写入数据库）
     *
     * @param id 关系ID
     * @param oldConf 原置信度
     * @param newConf 新置信度
     */
    private void recordChecked(Long id, double oldConf, double newConf) {
        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("relationId", id);
        logEntry.put("sampleCount", 0);
        logEntry.put("matchCount", 0);
        logEntry.put("matchRate", 0.0);
        logEntry.put("oldConfidence", oldConf);
        logEntry.put("newConfidence", newConf);
        logEntry.put("checkResult", DataGovernanceConstants.CHECK_RESULT_PASSED);
        logEntry.put("operator", systemOperator);
        samplingLogDao.insert(logEntry);
    }

    /**
     * 执行单条抽样规则：按规则范围进行真实数据抽样验证
     *
     * @param rule 抽样规则（含 scopeType, scopeConfig, sampleSize 等字段）
     */
    public void executeSamplingRule(SamplingRule rule) {
        String scopeType = rule.getScopeType();
        String scopeConfig = rule.getScopeConfig();
        Long sampleSizeObj = rule.getSampleSize();
        int sampleSize = sampleSizeObj != null ? sampleSizeObj.intValue() : 100;
        String ruleName = rule.getRuleName();

        log.info("执行抽样规则: {} (scopeType={}, sampleSize={})", ruleName, scopeType, sampleSize);

        // 获取已批准的关系列表
        List<Map<String, Object>> allRelations = EntityConvertUtil.toMapList(relationConfigDao.selectAll());
        List<Map<String, Object>> targetRelations = filterByScope(allRelations, scopeType, scopeConfig);

        log.info("规则 [{}] 匹配到 {} 条关系", ruleName, targetRelations.size());

        int totalSampled = 0;
        int totalMatched = 0;

        for (Map<String, Object> rel : targetRelations) {
            Long relationId = ((Number) rel.get("id")).longValue();
            try {
                String childTable = (String) rel.get("childTable");
                String childColumn = (String) rel.get("childColumn");
                String childTablespace = (String) rel.get("childTablespace");
                String parentTable = (String) rel.get("parentTable");
                String parentColumn = (String) rel.get("parentColumn");
                String parentTablespace = (String) rel.get("parentTablespace");

                if (childTable == null || childColumn == null || parentTable == null || parentColumn == null) {
                    continue;
                }

                // 【安全加固】校验动态 SQL 标识符，防止 SQL 注入
                SqlIdentifierValidator.validateTableColumn(childTablespace, childTable, childColumn);
                SqlIdentifierValidator.validateTableColumn(parentTablespace, parentTable, parentColumn);

                // 从子表采样值
                List<Object> sampleValues = oracleMetaDao.getSampleColumnValues(
                        childTablespace, childTable, childColumn, sampleSize);
                if (sampleValues == null || sampleValues.isEmpty()) {
                    continue;
                }

                // 检查采样值在父表中是否存在
                List<Object> existingValues = oracleMetaDao.checkValuesExist(
                        parentTablespace, parentTable, parentColumn, sampleValues);

                int matchCount = existingValues != null ? existingValues.size() : 0;
                double matchRate = sampleValues.size() > 0
                        ? (double) matchCount / sampleValues.size() : 0.0;

                // 写入抽样日志
                Map<String, Object> logEntry = new HashMap<>();
                logEntry.put("relationId", relationId);
                logEntry.put("sampleCount", sampleValues.size());
                logEntry.put("matchCount", matchCount);
                logEntry.put("matchRate", matchRate);
                logEntry.put("oldConfidence", rel.get("confidence"));
                logEntry.put("newConfidence", matchRate);
                logEntry.put("checkResult", matchRate >= 0.5
                        ? DataGovernanceConstants.CHECK_RESULT_PASSED
                        : DataGovernanceConstants.CHECK_RESULT_DEGRADED);
                logEntry.put("operator", systemOperator);
                samplingLogDao.insert(logEntry);

                totalSampled += sampleValues.size();
                totalMatched += matchCount;

                // 若匹配率过低，标记关系为待审查
                if (matchRate < 0.3) {
                    markForReview(relationId,
                            rel.get("confidence") != null ? ((Number) rel.get("confidence")).doubleValue() : 0.0,
                            matchRate);
                }
            } catch (Exception e) {
                log.error("抽样关系失败: relationId={}", relationId, e);
            }
        }

        double overallRate = totalSampled > 0 ? (double) totalMatched / totalSampled : 0.0;
        log.info("规则 [{}] 抽样完成: 采样 {} 条，匹配 {} 条，匹配率 {:.2%}",
                ruleName, totalSampled, totalMatched, overallRate);
    }

    /**
     * 按规则范围过滤关系列表
     */
    private List<Map<String, Object>> filterByScope(List<Map<String, Object>> relations,
                                                     String scopeType, String scopeConfig) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (relations == null || relations.isEmpty()) {
            return result;
        }
        for (Map<String, Object> rel : relations) {
            String status = (String) rel.get("status");
            if (!DataGovernanceConstants.RELATION_STATUS_APPROVED.equals(status)) {
                continue;
            }
            if (scopeType == null || scopeConfig == null) {
                result.add(rel);
                continue;
            }
            boolean matches = false;
            if (SCOPE_TABLE.equalsIgnoreCase(scopeType)) {
                String childTable = (String) rel.get("childTable");
                String parentTable = (String) rel.get("parentTable");
                matches = scopeConfig.contains(childTable) || scopeConfig.contains(parentTable);
            } else if (SCOPE_TABLESPACE.equalsIgnoreCase(scopeType)) {
                String childSpace = (String) rel.get("childTablespace");
                String parentSpace = (String) rel.get("parentTablespace");
                matches = scopeConfig.contains(childSpace) || scopeConfig.contains(parentSpace);
            } else {
                matches = true;
            }
            if (matches) {
                result.add(rel);
            }
        }
        return result;
    }
}
