package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.AnomalyAlertRuleMapper;
import avicit.form.datagovernance.entity.AnomalyAlertRule;
import org.springframework.stereotype.Service;

@Service

@DS("lcqd")
public class AnomalyAlertRuleServiceImpl extends BaseServiceImpl<AnomalyAlertRuleMapper, AnomalyAlertRule> implements IAnomalyAlertRuleService {
}
