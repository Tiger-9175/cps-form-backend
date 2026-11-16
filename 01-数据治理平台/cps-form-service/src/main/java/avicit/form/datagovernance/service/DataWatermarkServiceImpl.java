package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.DataWatermarkMapper;
import avicit.form.datagovernance.entity.DataWatermark;
import org.springframework.stereotype.Service;

@Service
public class DataWatermarkServiceImpl extends BaseServiceImpl<DataWatermarkMapper, DataWatermark> implements IDataWatermarkService {
}
