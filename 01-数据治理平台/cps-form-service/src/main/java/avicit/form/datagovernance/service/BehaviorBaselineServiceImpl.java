package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.BehaviorBaselineMapper;
import avicit.form.datagovernance.entity.BehaviorBaseline;
import org.springframework.stereotype.Service;

@Service

@DS("lcqd")
public class BehaviorBaselineServiceImpl extends BaseServiceImpl<BehaviorBaselineMapper, BehaviorBaseline> implements IBehaviorBaselineService {
}
