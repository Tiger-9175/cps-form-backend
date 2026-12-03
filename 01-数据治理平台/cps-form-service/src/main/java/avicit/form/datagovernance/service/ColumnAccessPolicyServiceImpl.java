package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.ColumnAccessPolicyMapper;
import avicit.form.datagovernance.entity.ColumnAccessPolicy;
import org.springframework.stereotype.Service;
import avicit.form.datagovernance.common.PageResult;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service

@DS("lcqd")
public class ColumnAccessPolicyServiceImpl extends BaseServiceImpl<ColumnAccessPolicyMapper, ColumnAccessPolicy> implements IColumnAccessPolicyService {

    @Override
    public PageResult<ColumnAccessPolicy> pageByTable(String tableName, int pageNum, int pageSize) {
        int safePageNum = pageNum < 1 ? 1 : pageNum;
        int safePageSize = pageSize < 1 ? 20 : pageSize;
        int offset = (safePageNum - 1) * safePageSize;
        List<ColumnAccessPolicy> items = baseMapper.selectByTable(tableName, offset, safePageSize);
        long total = baseMapper.countByTable(tableName);
        return new PageResult<>(items, total, safePageNum, safePageSize);
    }
}
