package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.DataWatermarkMapper;
import avicit.form.datagovernance.entity.DataWatermark;
import org.springframework.stereotype.Service;

@Service

@DS("lcqd")
public class DataWatermarkServiceImpl extends BaseServiceImpl<DataWatermarkMapper, DataWatermark> implements IDataWatermarkService {
}
