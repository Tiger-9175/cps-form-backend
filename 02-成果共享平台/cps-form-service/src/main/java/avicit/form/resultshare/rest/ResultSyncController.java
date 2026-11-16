package avicit.form.resultshare.rest;

import avicit.form.resultshare.common.ApiResponse;
import avicit.form.resultshare.common.RequestContext;
import avicit.form.resultshare.common.ResultShareException;
import avicit.form.resultshare.dto.ResultSyncColumnMeta;
import avicit.form.resultshare.dto.ResultSyncConfigResponse;
import avicit.form.resultshare.dto.ResultSyncConfigSaveRequest;
import avicit.form.resultshare.dto.ResultSyncPreviewResponse;
import avicit.form.resultshare.dto.ResultSyncProbeRequest;
import avicit.form.resultshare.entity.ResultSyncLog;
import avicit.form.resultshare.service.IResultSyncConfigService;
import avicit.form.resultshare.service.IResultSyncExecuteService;
import avicit.form.resultshare.service.ResultSyncColumnProbeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 数据同步配置接口（字段配置模块的「SQL 映射」页签）。
 *
 * <p>路由约定：类级 {@code /api/form/result-sync}；方法级 {@code /{资源}/{动作}}。</p>
 *
 * <p>执行同步接口（{@code POST /execute}）由 T03 提供，此处不含。</p>
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
@RestController
@RequestMapping("/api/form/result-sync")
public class ResultSyncController {

    @Autowired
    private IResultSyncConfigService syncConfigService;

    @Autowired
    private ResultSyncColumnProbeService probeService;

    @Autowired
    private IResultSyncExecuteService executeService;

    /**
     * 取该成果类型的同步配置（含映射明细）。
     *
     * @param categoryId 成果类型主键
     * @return 配置；未配置时 {@code data} 为空
     */
    @GetMapping("/config")
    public ApiResponse<ResultSyncConfigResponse> config(@RequestParam("categoryId") Long categoryId) {
        return ApiResponse.success(syncConfigService.detail(categoryId));
    }

    /**
     * 保存同步配置（覆盖式）。
     *
     * @param request 保存请求
     * @return 保存后的配置
     */
    @PostMapping("/config")
    public ApiResponse<ResultSyncConfigResponse> save(@RequestBody ResultSyncConfigSaveRequest request) {
        return ApiResponse.success(syncConfigService.save(request), "保存成功");
    }

    /**
     * 删除同步配置（同时解锁全部关联字段，历史采集值保留）。
     *
     * @param categoryId 成果类型主键
     * @return 操作结果
     */
    @DeleteMapping("/config")
    public ApiResponse<?> delete(@RequestParam("categoryId") Long categoryId) {
        return syncConfigService.delete(categoryId)
                ? ApiResponse.success("已删除数据同步配置")
                : ApiResponse.fail("该成果类型未配置数据同步");
    }

    /**
     * 解析源 SQL 的列（不取数据），供映射表格选择源列。
     *
     * @param request 含 sourceSql
     * @return 列元数据列表
     */
    @PostMapping("/probe")
    public ApiResponse<List<ResultSyncColumnMeta>> probe(@RequestBody ResultSyncProbeRequest request) {
        requireAdmin();
        if (request == null) {
            throw new ResultShareException("请求不能为空");
        }
        return ApiResponse.success(probeService.probe(request.getSourceSql()));
    }

    /**
     * 试运行：取源 SQL 前 N 行，确认映射是否正确（不写任何业务表）。
     *
     * @param request 含 sourceSql、limit（缺省 20，上限 100）
     * @return 列 + 前 N 行
     */
    @PostMapping("/preview")
    public ApiResponse<ResultSyncPreviewResponse> preview(@RequestBody ResultSyncProbeRequest request) {
        requireAdmin();
        if (request == null) {
            throw new ResultShareException("请求不能为空");
        }
        return ApiResponse.success(probeService.preview(request.getSourceSql(), request.getLimit()));
    }

    /**
     * 执行一次增量同步（「成果维护」页的「执行同步」按钮）。
     *
     * <p>单次最多处理配置的 {@code MAX_ROWS} 行（默认 500），只有配置了 SQL 映射
     * 且状态为 ENABLED 的成果类型可执行。</p>
     *
     * @param categoryId 成果类型主键
     * @return 本次执行结果（读 / 增 / 改 / 跳过 / 耗时）
     */
    @PostMapping("/execute")
    public ApiResponse<ResultSyncLog> execute(@RequestParam("categoryId") Long categoryId) {
        return ApiResponse.success(executeService.execute(categoryId), "同步完成");
    }

    /**
     * 立即全量对账（把源端已删除的同步记录置入回收站）。
     *
     * <p><b>危险操作</b>：要求源 SQL 返回的是全量数据。建议只在配置了
     * {@code FULL_CHECK_INTERVAL_MIN} 定时对账时使用本接口做临时补跑。</p>
     *
     * @param categoryId 成果类型主键
     * @return 本次软删条数
     */
    @PostMapping("/reconcile")
    public ApiResponse<?> reconcile(@RequestParam("categoryId") Long categoryId) {
        if (!avicit.form.resultshare.common.RequestContext.isAdmin()) {
            throw new avicit.form.resultshare.common.ResultShareException("您没有该操作权限");
        }
        int deleted = executeService.reconcile(categoryId);
        return ApiResponse.success("对账完成，软删 " + deleted + " 条");
    }

    /**
     * 最近执行日志（「执行同步」确认弹窗展示"上次执行"用）。
     *
     * @param categoryId 成果类型主键
     * @param limit      条数（缺省 20）
     * @return 日志列表
     */
    @GetMapping("/log")
    public ApiResponse<List<ResultSyncLog>> logs(@RequestParam("categoryId") Long categoryId,
                                                 @RequestParam(value = "limit", defaultValue = "20") int limit) {
        return ApiResponse.success(syncConfigService.recentLogs(categoryId, limit));
    }

    private static void requireAdmin() {
        if (!RequestContext.isAdmin()) {
            throw new ResultShareException("您没有该操作权限");
        }
    }
}
