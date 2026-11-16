package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.DataGovernanceConstants;
import avicit.form.datagovernance.dto.SamplingRuleCreateRequest;
import avicit.form.datagovernance.dto.SamplingRuleUpdateRequest;
import avicit.form.datagovernance.dao.SamplingRuleDao;
import avicit.form.datagovernance.entity.SamplingRule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 抽样规则服务
 * 提供 SAMPLING_RULE 表的 CRUD 操作及按频率判断是否应执行
 */
@Service
@DS("lcqd")
public class SamplingRuleService {

    private static final Logger log = LoggerFactory.getLogger(SamplingRuleService.class);

    private static final String FREQ_DAILY = "DAILY";
    private static final String FREQ_WEEKLY = "WEEKLY";
    private static final String FREQ_MONTHLY = "MONTHLY";

    @Autowired
    private SamplingRuleDao samplingRuleDao;

    // 写操作必须清除 samplingRules 缓存（getEnabledRules 使用 @Cacheable("samplingRules")）
    @CacheEvict(value = "samplingRules", allEntries = true)
    public void createRule(SamplingRule entity) {
        samplingRuleDao.insert(entity);
    }

    @CacheEvict(value = "samplingRules", allEntries = true)
    public void updateRule(SamplingRule entity) {
        samplingRuleDao.update(entity);
    }

    /**
     * 创建抽样规则（DTO 重载）。
     * <p>将 DTO 转为 Entity 后委托给原 Entity 方法，保持原业务逻辑不变。</p>
     * <p>DAO insert 通过 selectKey 将生成的 ID 回写到 Entity，因此返回 Entity 以便调用方读取 ID。</p>
     *
     * @param request 抽样规则新增请求 DTO
     * @return 包含回写 ID 的 Entity
     */
    // 内部 this.createRule(entity) 属自调用，不触发上方 @CacheEvict，故本方法也要标注
    @CacheEvict(value = "samplingRules", allEntries = true)
    public SamplingRule createRule(SamplingRuleCreateRequest request) {
        SamplingRule entity = new SamplingRule();
        if (request != null) {
            entity.setRuleName(request.getRuleName());
            entity.setEnabled(request.getEnabled() == null ? "1" : String.valueOf(request.getEnabled()));
        }
        createRule(entity);
        return entity;
    }

    /**
     * 更新抽样规则（DTO 重载）。
     * <p>将 path id 与 DTO 字段一同转为 Entity 后委托给原 Entity 方法，保持原业务逻辑不变。</p>
     *
     * @param id 路径参数：规则 ID
     * @param request 抽样规则更新请求 DTO
     */
    @CacheEvict(value = "samplingRules", allEntries = true)
    public void updateRule(Long id, SamplingRuleUpdateRequest request) {
        SamplingRule entity = new SamplingRule();
        entity.setId(id);
        if (request != null) {
            entity.setRuleName(request.getRuleName());
            if (request.getEnabled() != null) {
                entity.setEnabled(String.valueOf(request.getEnabled()));
            }
        }
        updateRule(entity);
    }

    @CacheEvict(value = "samplingRules", allEntries = true)
    public void deleteRule(Long id) {
        samplingRuleDao.delete(id);
    }

    public SamplingRule getRuleById(Long id) {
        return samplingRuleDao.findById(id);
    }

    public List<SamplingRule> getAllRules() {
        return samplingRuleDao.findAll();
    }

    @Cacheable(value = "samplingRules")
    public List<SamplingRule> getEnabledRules() {
        return samplingRuleDao.findAllEnabled();
    }

    /**
     * 判断规则是否应该执行
     * 按频率（DAILY/WEEKLY/MONTHLY）+ 上次执行时间判断
     *
     * @param rule 抽样规则（含 frequency 和 lastRunTime 字段）
     * @return true-应该执行，false-不应执行
     */
    public boolean shouldExecute(SamplingRule rule) {
        String freq = rule.getFrequency();
        if (DataGovernanceConstants.SOURCE_MANUAL.equals(freq)) {
            return false;
        }
        String lastRunTime = rule.getLastRunTime();
        if (lastRunTime == null) {
            return true;
        }
        Date lastRun = toDate(lastRunTime);
        if (lastRun == null) {
            return true;
        }
        Calendar cal = Calendar.getInstance();
        cal.setTime(lastRun);
        if (FREQ_DAILY.equals(freq)) {
            cal.add(Calendar.DAY_OF_MONTH, 1);
        } else if (FREQ_WEEKLY.equals(freq)) {
            cal.add(Calendar.WEEK_OF_YEAR, 1);
        } else if (FREQ_MONTHLY.equals(freq)) {
            cal.add(Calendar.MONTH, 1);
        } else {
            return false;
        }
        return cal.getTime().before(new Date());
    }

    private Date toDate(Object value) {
        if (value instanceof Date) {
            return (Date) value;
        }
        if (value instanceof String) {
            try {
                return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse((String) value);
            } catch (Exception e) {
                log.warn("日期解析失败: {}", value);
            }
        }
        return null;
    }
}
