package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.AnomalyEventMapper;
import avicit.form.datagovernance.entity.AnomalyEvent;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service

@DS("lcqd")
public class AnomalyEventServiceImpl extends BaseServiceImpl<AnomalyEventMapper, AnomalyEvent> implements IAnomalyEventService {

    @Override
    public PageResult<AnomalyEvent> pageBySeverity(String severity, int pageNum, int pageSize) {
        int safePageNum = pageNum < 1 ? 1 : pageNum;
        int safePageSize = pageSize < 1 ? 20 : pageSize;
        int offset = (safePageNum - 1) * safePageSize;
        List<AnomalyEvent> items = baseMapper.selectBySeverity(severity, offset, safePageSize);
        long total = baseMapper.countBySeverity(severity);
        return new PageResult<>(items, total, safePageNum, safePageSize);
    }

    @Override
    public Map<String, Object> getStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("total", baseMapper.selectCount());

        Map<String, Object> byType = new LinkedHashMap<>();
        for (Map<String, Object> row : baseMapper.selectTypeStats()) {
            byType.put(String.valueOf(row.get("name")), row.get("cnt"));
        }
        stats.put("byType", byType);

        Map<String, Object> bySeverity = new LinkedHashMap<>();
        for (Map<String, Object> row : baseMapper.selectSeverityStats()) {
            bySeverity.put(String.valueOf(row.get("name")), row.get("cnt"));
        }
        stats.put("bySeverity", bySeverity);

        return stats;
    }
}
