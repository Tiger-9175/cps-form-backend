package avicit.form.resultshare.service;

import avicit.form.resultshare.common.RequestContext;
import avicit.form.resultshare.common.base.BaseServiceImpl;
import avicit.form.resultshare.dao.ResultOperationLogDao;
import avicit.form.resultshare.entity.ResultOperationLog;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * {@link IResultOperationLogService} 实现。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
@Service
public class ResultOperationLogServiceImpl
        extends BaseServiceImpl<ResultOperationLogDao, ResultOperationLog>
        implements IResultOperationLogService {

    private static final String TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void log(String action, String targetType, Long targetId, String targetName,
                    String beforeValue, String afterValue) {
        ResultOperationLog entity = new ResultOperationLog();
        entity.setOperator(RequestContext.currentOperator());
        entity.setAction(action);
        entity.setTargetType(targetType);
        entity.setTargetId(targetId);
        entity.setTargetName(targetName);
        entity.setBeforeValue(beforeValue);
        entity.setAfterValue(afterValue);
        entity.setOpTime(new SimpleDateFormat(TIME_PATTERN).format(new Date()));
        baseMapper.insert(entity);
    }
}
