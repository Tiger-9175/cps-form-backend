package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.SensitiveDiscoveryResultMapper;
import avicit.form.datagovernance.entity.SensitiveDiscoveryResult;
import org.springframework.stereotype.Service;
import avicit.form.datagovernance.common.PageResult;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service

@DS("lcqd")
public class SensitiveDiscoveryResultServiceImpl extends BaseServiceImpl<SensitiveDiscoveryResultMapper, SensitiveDiscoveryResult> implements ISensitiveDiscoveryResultService {

    @Override
    public PageResult<SensitiveDiscoveryResult> pageByTaskId(Long taskId, int pageNum, int pageSize) {
        int safePageNum = pageNum < 1 ? 1 : pageNum;
        int safePageSize = pageSize < 1 ? 20 : pageSize;
        int offset = (safePageNum - 1) * safePageSize;
        List<SensitiveDiscoveryResult> items = baseMapper.selectByTaskId(taskId, offset, safePageSize);
        long total = baseMapper.countByTaskId(taskId);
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
        return stats;
    }
}
