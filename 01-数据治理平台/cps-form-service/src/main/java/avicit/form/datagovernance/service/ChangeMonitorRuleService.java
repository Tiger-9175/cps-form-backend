package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dto.ChangeMonitorRuleCreateRequest;
import avicit.form.datagovernance.dto.ChangeMonitorRuleUpdateRequest;
import avicit.form.datagovernance.dao.ChangeMonitorRuleDao;
import avicit.form.datagovernance.entity.ChangeMonitorRule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

@Service
@DS("lcqd")
public class ChangeMonitorRuleService implements IChangeMonitorRuleService {

    private static final Logger log = LoggerFactory.getLogger(ChangeMonitorRuleService.class);

    @Autowired
    private ChangeMonitorRuleDao changeMonitorRuleDao;

    @Autowired
    private SchemaMonitorService schemaMonitorService;

    // 写操作必须清除 changemonitorrules 缓存（getEnabledRules 使用 @Cacheable("changeMonitorRules")）
    @CacheEvict(value = "changeMonitorRules", allEntries = true)
    public void createRule(ChangeMonitorRule entity) {
        changeMonitorRuleDao.insert(entity);
        log.info("创建变更监控规则: {}", entity.getRuleName());
    }

    @CacheEvict(value = "changeMonitorRules", allEntries = true)
    public void updateRule(ChangeMonitorRule entity) {
        changeMonitorRuleDao.update(entity);
        log.info("更新变更监控规则: id={}", entity.getId());
    }

    /**
     * 创建变更监控规则（DTO 重载）。
     * <p>将 DTO 转为 Map 后委托给原 Map 方法，保持原业务逻辑不变。</p>
     *
     * @param request 监控规则新增请求 DTO
     */
    // 注意：此处内部 this.createRule(entity) 属自调用，不会触发上方的 @CacheEvict，故本方法也要标注
    @CacheEvict(value = "changeMonitorRules", allEntries = true)
    public void createRule(ChangeMonitorRuleCreateRequest request) {
        // 将 DTO 转为 Entity，保持与原 Map 方法一致的键值映射
        ChangeMonitorRule entity = new ChangeMonitorRule();
        if (request != null) {
            entity.setRuleName(request.getRuleName());
            entity.setEnabled(request.getEnabled() != null ? String.valueOf(request.getEnabled()) : null);
        }
        createRule(entity);
    }

    /**
     * 更新变更监控规则（DTO 重载）。
     * <p>将 path id 与 DTO 字段一同转为 Map 后委托给原 Map 方法，保持原业务逻辑不变。</p>
     *
     * @param id 路径参数：规则 ID
     * @param request 监控规则更新请求 DTO
     */
    @CacheEvict(value = "changeMonitorRules", allEntries = true)
    public void updateRule(Long id, ChangeMonitorRuleUpdateRequest request) {
        // 将 path id 与 DTO 字段一同转为 Entity，保持与原 Map 方法一致的键值映射
        ChangeMonitorRule entity = new ChangeMonitorRule();
        entity.setId(id);
        if (request != null) {
            entity.setRuleName(request.getRuleName());
            entity.setEnabled(request.getEnabled() != null ? String.valueOf(request.getEnabled()) : null);
        }
        updateRule(entity);
    }

    @CacheEvict(value = "changeMonitorRules", allEntries = true)
    public void deleteRule(Long id) {
        changeMonitorRuleDao.delete(id);
        log.info("删除变更监控规则: id={}", id);
    }

    public ChangeMonitorRule getRuleById(Long id) {
        return changeMonitorRuleDao.findById(id);
    }

    public List<ChangeMonitorRule> getAllRules() {
        return changeMonitorRuleDao.findAll();
    }

    @Cacheable(value = "changeMonitorRules")
    public List<ChangeMonitorRule> getEnabledRules() {
        return changeMonitorRuleDao.findAllEnabled();
    }

    /**
     * 业务方法：executeRule。
     *
     * @param ruleId Long
     * @param operator String
     *
     * @return Map<String, Object> 结果键值对
     */
    public Map<String, Object> executeRule(Long ruleId, String operator) {
        Map<String, Object> result = new HashMap<>();
        try {
            ChangeMonitorRule rule = changeMonitorRuleDao.findById(ruleId);
            if (rule == null) {
                result.put("success", false);
                result.put("message", "规则不存在: id=" + ruleId);
                return result;
            }
            String scopeType = rule.getScopeType();
            String scopeConfig = rule.getScopeConfig();
            log.info("执行变更监控规则: id={}, scopeType={}, operator={}", ruleId, scopeType, operator);

            Map<String, Object> checkResult = schemaMonitorService.runChangeCheck(scopeType, scopeConfig);
            changeMonitorRuleDao.updateLastRunTime(ruleId);
            log.info("变更监控规则执行完成: id={}, changesFound={}", ruleId, checkResult.get("changesFound"));

            result.put("success", true);
            result.put("data", checkResult);
            result.put("message", "执行完成");
        } catch (Exception e) {
            log.error("执行变更监控规则失败: id={}, error={}", ruleId, e.getMessage(), e);
            result.put("success", false);
            result.put("message", "执行失败: " + e.getMessage());
        }
        return result;
    }
}
