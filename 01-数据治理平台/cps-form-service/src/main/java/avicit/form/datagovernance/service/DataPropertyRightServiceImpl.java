package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.DataPropertyRightMapper;
import avicit.form.datagovernance.entity.DataPropertyRight;
import org.springframework.stereotype.Service;

@Service

@DS("lcqd")
public class DataPropertyRightServiceImpl extends BaseServiceImpl<DataPropertyRightMapper, DataPropertyRight> implements IDataPropertyRightService {
}
