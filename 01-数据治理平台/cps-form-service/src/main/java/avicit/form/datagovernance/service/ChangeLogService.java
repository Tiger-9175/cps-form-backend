package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dto.ChangeLogQueryDTO;
import avicit.form.datagovernance.common.EntityConvertUtil;
import avicit.form.datagovernance.dao.AuditLogDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 变更日志 Service
 * 委托 AuditLogDao 进行审计日志的分页查询与计数。
 * @author datagovernance Team
 */
@Service
@DS("lcqd")
public class ChangeLogService implements IChangeLogService {

    @Autowired
    private AuditLogDao auditLogDao;

    /**
     * 业务方法：queryChangeLogList。
     *
     * @param query ChangeLogQueryDTO
     *
     * @return List<Map<String, Object>> 结果列表
     */
    public List<Map<String, Object>> queryChangeLogList(ChangeLogQueryDTO query) {
        String action = query.getChangeType();
        String keyword = coalesceKeyword(query);
        int startRow = (query.getPageNum() - 1) * query.getPageSize();
        int endRow = query.getPageNum() * query.getPageSize();
        List<Map<String, Object>> logs = auditLogDao.selectReviewHistoryByPage(action, keyword, startRow, endRow);
        return EntityConvertUtil.toMapList(logs);
    }

    public int countChangeLogList(ChangeLogQueryDTO query) {
        String action = query.getChangeType();
        String keyword = coalesceKeyword(query);
        return auditLogDao.selectReviewHistoryCount(action, keyword);
    }

    private String coalesceKeyword(ChangeLogQueryDTO query) {
        if (query.getTableName() != null && !query.getTableName().isEmpty()) return query.getTableName();
        if (query.getKeyword() != null && !query.getKeyword().isEmpty()) return query.getKeyword();
        return null;
    }
}
