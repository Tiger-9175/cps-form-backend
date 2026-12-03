package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.RowAccessPolicyMapper;
import avicit.form.datagovernance.entity.RowAccessPolicy;
import org.springframework.stereotype.Service;

@Service

@DS("lcqd")
public class RowAccessPolicyServiceImpl extends BaseServiceImpl<RowAccessPolicyMapper, RowAccessPolicy> implements IRowAccessPolicyService {
}
