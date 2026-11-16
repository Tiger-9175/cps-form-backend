package avicit.form.resultshare.service;

import avicit.form.resultshare.dto.ResultSyncConfigResponse;
import avicit.form.resultshare.dto.ResultSyncConfigSaveRequest;
import avicit.form.resultshare.entity.ResultSyncLog;

import java.util.List;

/**
 * 数据同步配置服务。
 *
 * <p>一个成果类型最多一条配置。保存为<b>整体覆盖式</b>：提交的映射集合即最终集合，
 * 未出现在其中的历史字段会被解锁（恢复可编辑），已采集的历史值保留。</p>
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
public interface IResultSyncConfigService {

    /**
     * 按成果类型取配置（含映射明细）。
     *
     * @param categoryId 成果类型主键
     * @return 配置；未配置时返回 null
     */
    ResultSyncConfigResponse detail(Long categoryId);

    /**
     * 保存配置（新增或覆盖）。
     *
     * @param request 保存请求
     * @return 保存后的配置
     */
    ResultSyncConfigResponse save(ResultSyncConfigSaveRequest request);

    /**
     * 删除配置（同时删除映射、解锁全部相关字段）。
     *
     * @param categoryId 成果类型主键
     * @return 是否删除成功（未配置时返回 false）
     */
    boolean delete(Long categoryId);

    /**
     * 取最近的执行日志。
     *
     * @param categoryId 成果类型主键
     * @param limit      条数（内部收敛到 1~200）
     * @return 日志列表
     */
    List<ResultSyncLog> recentLogs(Long categoryId, int limit);

    /**
     * 该成果类型是否可执行同步（配置启用 + 有映射 + 有主键列）。
     *
     * <p>供「成果维护」判断「执行同步」按钮是否可用；执行入口仍会二次校验。</p>
     *
     * @param categoryId 成果类型主键
     * @return 可执行返回 true
     */
    boolean isExecutable(Long categoryId);
}
