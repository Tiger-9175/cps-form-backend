package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.ComplianceItemMappingMapper;
import avicit.form.datagovernance.entity.ComplianceItemMapping;
import org.springframework.stereotype.Service;
import avicit.form.datagovernance.common.PageResult;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service

@DS("lcqd")
public class ComplianceItemMappingServiceImpl extends BaseServiceImpl<ComplianceItemMappingMapper, ComplianceItemMapping> implements IComplianceItemMappingService {

    @Override
    public PageResult<ComplianceItemMapping> pageByRequirementId(Long requirementId, int pageNum, int pageSize) {
        int safePageNum = pageNum < 1 ? 1 : pageNum;
        int safePageSize = pageSize < 1 ? 20 : pageSize;
        int offset = (safePageNum - 1) * safePageSize;
        List<ComplianceItemMapping> items = baseMapper.selectByRequirementId(requirementId, offset, safePageSize);
        long total = baseMapper.countByRequirementId(requirementId);
        return new PageResult<>(items, total, safePageNum, safePageSize);
    }

    @Override
    public int batchSave(List<ComplianceItemMapping> list) {
        if (list == null || list.isEmpty()) {
            return 0;
        }
        baseMapper.batchInsert(list);
        return list.size();
    }
}
