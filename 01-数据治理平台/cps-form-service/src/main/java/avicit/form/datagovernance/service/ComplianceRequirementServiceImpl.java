package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.ComplianceRequirementMapper;
import avicit.form.datagovernance.entity.ComplianceRequirement;
import org.springframework.stereotype.Service;

@Service

@DS("lcqd")
public class ComplianceRequirementServiceImpl extends BaseServiceImpl<ComplianceRequirementMapper, ComplianceRequirement> implements IComplianceRequirementService {
}
