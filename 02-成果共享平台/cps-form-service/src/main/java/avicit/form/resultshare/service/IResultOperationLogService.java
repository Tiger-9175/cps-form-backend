package avicit.form.resultshare.service;

import avicit.form.resultshare.common.PageResult;
import avicit.form.resultshare.common.base.IService;
import avicit.form.resultshare.entity.ResultOperationLog;

/**
 * 操作日志服务（对应 §7.1 #41，P1-06）。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public interface IResultOperationLogService extends IService<ResultOperationLog> {

    /**
     * 记录一条操作日志（操作人取自 {@code X-User-Id}，时间取当前）。
     *
     * @param action     动作码（如 FIELD_CREATE / RESULT_DELETE / ATTACH_UPLOAD）
     * @param targetType 目标类型（FIELD_DEF / RESULT / ATTACHMENT / CATEGORY）
     * @param targetId   目标主键
     * @param targetName 目标名称
     * @param beforeValue 变更前快照（JSON，可空）
     * @param afterValue  变更后快照（JSON，可空）
     */
    void log(String action, String targetType, Long targetId, String targetName,
             String beforeValue, String afterValue);

    /**
     * 分页查询操作日志（当前按主键顺序）。
     *
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 分页结果
     */
    @Override
    PageResult<ResultOperationLog> page(int pageNum, int pageSize);
}
