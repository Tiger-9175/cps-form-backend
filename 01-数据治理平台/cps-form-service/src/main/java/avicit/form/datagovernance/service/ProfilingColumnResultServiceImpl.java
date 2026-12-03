package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.ProfilingColumnResultMapper;
import avicit.form.datagovernance.entity.ProfilingColumnResult;
import org.springframework.stereotype.Service;

@Service

@DS("lcqd")
public class ProfilingColumnResultServiceImpl extends BaseServiceImpl<ProfilingColumnResultMapper, ProfilingColumnResult> implements IProfilingColumnResultService {
}
