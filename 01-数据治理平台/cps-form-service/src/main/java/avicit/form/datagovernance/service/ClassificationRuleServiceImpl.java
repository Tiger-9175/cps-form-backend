package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.annotation.AuditLog;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.ClassificationRuleDao;
import avicit.form.datagovernance.entity.ClassificationRule;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 分类识别规则 Service 实现
 *
 * <p>继承 {@link BaseServiceImpl}，自动获得通用 CRUD 实现；
 * 同时合并原 {@code ClassificationRuleService} 的识别规则业务逻辑
 * （查询、启用/禁用切换、唯一性校验等）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Service
@DS("lcqd")
public class ClassificationRuleServiceImpl
        extends BaseServiceImpl<ClassificationRuleDao, ClassificationRule>
        implements IClassificationRuleService {

    /** 查询所有规则 */
    @Override
    public List<ClassificationRule> findAll() {
        return baseMapper.findAll();
    }

    /** 查询所有启用的规则 */
    @Override
    public List<ClassificationRule> findAllEnabled() {
        return baseMapper.findAllEnabled();
    }

    /** 根据ID查询 */
    @Override
    public ClassificationRule findById(Long id) {
        return baseMapper.findById(id);
    }

    /** 根据规则名称查询（唯一性校验） */
    @Override
    public ClassificationRule findByName(String ruleName) {
        return baseMapper.findByName(ruleName);
    }

    /** 新增规则 */
    @AuditLog(operationType = "INSERT", detail = "保存分类规则")
    @Override
    public void insert(ClassificationRule rule) {
        baseMapper.insert(rule);
    }

    /** 更新规则 */
    @Override
    public void update(ClassificationRule rule) {
        baseMapper.update(rule);
    }

    /** 删除规则 */
    @Override
    public void delete(Long id) {
        baseMapper.delete(id);
    }

    /** 切换启用状态（Y/N 互转） */
    @Override
    public void toggleEnabled(Long id) {
        ClassificationRule rule = baseMapper.findById(id);
        if (rule != null) {
            String newStatus = rule.toggleEnabled();
            baseMapper.toggleEnabled(id, newStatus);
        }
    }
}
