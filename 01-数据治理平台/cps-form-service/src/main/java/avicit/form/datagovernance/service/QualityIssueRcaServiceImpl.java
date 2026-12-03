package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.QualityIssueRcaMapper;
import avicit.form.datagovernance.entity.QualityIssueRca;
import org.springframework.stereotype.Service;

@Service

@DS("lcqd")
public class QualityIssueRcaServiceImpl extends BaseServiceImpl<QualityIssueRcaMapper, QualityIssueRca> implements IQualityIssueRcaService {
}
