package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.DynamicMaskLogMapper;
import avicit.form.datagovernance.entity.DynamicMaskLog;
import org.springframework.stereotype.Service;
import avicit.form.datagovernance.common.PageResult;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service

@DS("lcqd")
public class DynamicMaskLogServiceImpl extends BaseServiceImpl<DynamicMaskLogMapper, DynamicMaskLog> implements IDynamicMaskLogService {

    @Override
    public PageResult<DynamicMaskLog> pageByRuleId(Long ruleId, int pageNum, int pageSize) {
        int safePageNum = pageNum < 1 ? 1 : pageNum;
        int safePageSize = pageSize < 1 ? 20 : pageSize;
        int offset = (safePageNum - 1) * safePageSize;
        List<DynamicMaskLog> items = baseMapper.selectByRuleId(ruleId, offset, safePageSize);
        long total = baseMapper.countByRuleId(ruleId);
        return new PageResult<>(items, total, safePageNum, safePageSize);
    }

    @Override
    public PageResult<DynamicMaskLog> pageByTimeRange(String startTime, String endTime, int pageNum, int pageSize) {
        int safePageNum = pageNum < 1 ? 1 : pageNum;
        int safePageSize = pageSize < 1 ? 20 : pageSize;
        int offset = (safePageNum - 1) * safePageSize;
        List<DynamicMaskLog> items = baseMapper.selectByTimeRange(startTime, endTime, offset, safePageSize);
        long total = baseMapper.countByTimeRange(startTime, endTime);
        return new PageResult<>(items, total, safePageNum, safePageSize);
    }
}
