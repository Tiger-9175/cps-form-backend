package avicit.form.datagovernance.rest;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.ProfilingColumnResult;
import avicit.form.datagovernance.service.IProfilingColumnResultService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/form/profiling-column-result")
@DS("lcqd")
public class ProfilingColumnResultController extends BaseController<IProfilingColumnResultService, ProfilingColumnResult> {
    @Autowired
    private IProfilingColumnResultService profilingColumnResultService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    public void configure() { setService(this.profilingColumnResultService); }

    @GetMapping("/page")
    public ApiResponse<PageResult<ProfilingColumnResult>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    /**
     * 列结果列表（P1 建设 2026-08-31：支持按 taskId 过滤画像列结果）
     *
     * <p>GET /api/form/profiling-column-result/list?taskId=1
     * 传 taskId 时返回该画像任务的列级结果（按 ID 升序）；不传时返回全量。</p>
     */
    @GetMapping("/list")
    public ApiResponse<?> list(@RequestParam(required = false) Long taskId) {
        if (taskId == null) {
            return doList();
        }
        String sql = "SELECT ID AS \"id\", TASK_ID AS \"taskId\", COLUMN_NAME AS \"columnName\", "
                + "DATA_TYPE AS \"dataType\", TOTAL_COUNT AS \"totalCount\", DISTINCT_COUNT AS \"distinctCount\", "
                + "NULL_COUNT AS \"nullCount\", NULL_RATE AS \"nullRate\", ZERO_COUNT AS \"zeroCount\", "
                + "ZERO_RATE AS \"zeroRate\", EMPTY_COUNT AS \"emptyCount\", EMPTY_RATE AS \"emptyRate\", "
                + "MIN_VALUE AS \"minValue\", MAX_VALUE AS \"maxValue\", AVG_VALUE AS \"avgValue\", "
                + "MEDIAN_VALUE AS \"medianValue\", STDDEV_VALUE AS \"stddevValue\", TOP_VALUES AS \"topValues\", "
                + "PATTERN_MATCH AS \"patternMatch\", PATTERN_RATE AS \"patternRate\", "
                + "OUTLIER_COUNT AS \"outlierCount\", QUALITY_SCORE AS \"qualityScore\", "
                + "COALESCE(TO_CHAR(CREATE_TIME,'YYYY-MM-DD HH24:MI:SS'),'') AS \"createTime\" "
                + "FROM DG_PROFILING_COLUMN_RESULT WHERE TASK_ID = ? ORDER BY ID ASC";
        return ApiResponse.success(jdbcTemplate.queryForList(sql, taskId));
    }

    @GetMapping("/{id}")
    public ApiResponse<ProfilingColumnResult> getById(@PathVariable Long id) { return doGetById(id); }

    @PostMapping
    public ApiResponse<?> save(@RequestBody ProfilingColumnResult entity) { return doSave(entity); }

    @PutMapping
    public ApiResponse<?> update(@RequestBody ProfilingColumnResult entity) { return doUpdate(entity); }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) { return doRemove(id); }
}
