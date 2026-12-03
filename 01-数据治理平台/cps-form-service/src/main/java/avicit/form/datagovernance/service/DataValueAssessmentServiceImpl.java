package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.DataValueAssessmentMapper;
import avicit.form.datagovernance.entity.DataValueAssessment;
import org.springframework.stereotype.Service;

@Service

@DS("lcqd")
public class DataValueAssessmentServiceImpl extends BaseServiceImpl<DataValueAssessmentMapper, DataValueAssessment> implements IDataValueAssessmentService {
}
