package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.RowAccessPolicyMapper;
import avicit.form.datagovernance.entity.RowAccessPolicy;
import org.springframework.stereotype.Service;

@Service
public class RowAccessPolicyServiceImpl extends BaseServiceImpl<RowAccessPolicyMapper, RowAccessPolicy> implements IRowAccessPolicyService {
}
