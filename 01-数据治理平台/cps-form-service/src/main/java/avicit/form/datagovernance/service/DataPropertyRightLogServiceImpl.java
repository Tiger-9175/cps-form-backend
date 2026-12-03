package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.DataPropertyRightLogMapper;
import avicit.form.datagovernance.entity.DataPropertyRightLog;
import org.springframework.stereotype.Service;

@Service

@DS("lcqd")
public class DataPropertyRightLogServiceImpl extends BaseServiceImpl<DataPropertyRightLogMapper, DataPropertyRightLog> implements IDataPropertyRightLogService {
}
