package avicit.form.datagovernance.mdm.service;

import avicit.form.datagovernance.mdm.util.MdmUserContext;
import avicit.form.datagovernance.mdm.dao.MdmMatchRuleDao;
import avicit.form.datagovernance.mdm.entity.MdmMatchRule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * MDM 匹配规则 Service 实现。
 * <p>
 * 提供匹配规则的简单 CRUD 操作，无复杂业务校验。
 * </p>
 *
 * @author OracleTrac Team
 * @since V4.0.0
 */
@Service
@DS("lcqd")
public class MdmMatchRuleServiceImpl implements MdmMatchRuleService {

    private static final Logger log = LoggerFactory.getLogger(MdmMatchRuleServiceImpl.class);

    @Autowired
    private MdmMatchRuleDao mdmMatchRuleDao;

    @Override
    public List<MdmMatchRule> listRulesByDomain(Long domainId) {
        log.debug("查询域下匹配规则, domainId={}", domainId);
        List<MdmMatchRule> list = mdmMatchRuleDao.findRulesByDomainId(domainId);
        return list != null ? list : Collections.emptyList();
    }

    @Override
    public MdmMatchRule createRule(MdmMatchRule rule) {
        // 2026-12-01：写入审计字段（表里有列但此前从未赋值）
        String _op = MdmUserContext.currentUser();
        if (rule.getCreateBy() == null || rule.getCreateBy().trim().isEmpty()) {
            rule.setCreateBy(_op);
        }
        rule.setUpdateBy(_op);
        log.info("创建匹配规则, domainId={}, ruleName={}", rule.getDomainId(), rule.getRuleName());
        mdmMatchRuleDao.insertRule(rule);
        return rule;
    }

    @Override
    public MdmMatchRule updateRule(MdmMatchRule rule) {
        // 2026-12-01：写入审计字段（表里有列但此前从未赋值）
        String _op = MdmUserContext.currentUser();
        rule.setUpdateBy(_op);
        log.info("更新匹配规则, id={}", rule.getId());
        mdmMatchRuleDao.updateRule(rule);
        return rule;
    }

    @Override
    public void deleteRule(Long id) {
        log.info("删除匹配规则, id={}", id);
        mdmMatchRuleDao.deleteRule(id);
    }
}
