package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.WatermarkTraceLogMapper;
import avicit.form.datagovernance.entity.WatermarkTraceLog;
import org.springframework.stereotype.Service;

import java.util.List;

@Service

@DS("lcqd")
public class WatermarkTraceLogServiceImpl extends BaseServiceImpl<WatermarkTraceLogMapper, WatermarkTraceLog> implements IWatermarkTraceLogService {

    @Override
    public PageResult<WatermarkTraceLog> pageByWatermark(Long watermarkId, int pageNum, int pageSize) {
        int safePageNum = pageNum < 1 ? 1 : pageNum;
        int safePageSize = pageSize < 1 ? 20 : pageSize;
        int offset = (safePageNum - 1) * safePageSize;
        List<WatermarkTraceLog> items = baseMapper.selectByWatermark(watermarkId, offset, safePageSize);
        long total = baseMapper.countByWatermark(watermarkId);
        return new PageResult<>(items, total, safePageNum, safePageSize);
    }

    @Override
    public WatermarkTraceLog trace(String markContent) {
        if (markContent == null || markContent.trim().isEmpty()) {
            return null;
        }
        List<WatermarkTraceLog> hits = baseMapper.selectByContent(markContent.trim());
        return (hits == null || hits.isEmpty()) ? null : hits.get(0);
    }
}
