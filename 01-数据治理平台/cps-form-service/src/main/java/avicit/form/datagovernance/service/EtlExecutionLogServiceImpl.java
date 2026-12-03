package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.EtlExecutionLogMapper;
import avicit.form.datagovernance.entity.EtlExecutionLog;
import org.springframework.stereotype.Service;

import java.util.List;

@Service

@DS("lcqd")
public class EtlExecutionLogServiceImpl extends BaseServiceImpl<EtlExecutionLogMapper, EtlExecutionLog> implements IEtlExecutionLogService {

    @Override
    public List<EtlExecutionLog> listByPipelineId(Long pipelineId) {
        return baseMapper.selectByPipelineId(pipelineId);
    }
}
