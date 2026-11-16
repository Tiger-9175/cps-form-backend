package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dao.QualityCheckTaskDao;
import avicit.form.datagovernance.entity.QualityCheckTask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 质量检查任务控制器（2026-08-31 P1 建设）。
 *
 * <p>暴露 QualityCheckTaskDao.findByPage/count，供质量驾驶舱展示"检查任务记录"。
 * 此前前端已在调用 /quality/check-tasks/page 但后端无此路由，导致驾驶舱任务列表一直为空。</p>
 */
@RestController
@RequestMapping("/api/form/quality/check-tasks")
@DS("lcqd")
public class QualityCheckTaskController {

    private static final Logger log = LoggerFactory.getLogger(QualityCheckTaskController.class);

    @Autowired
    private QualityCheckTaskDao qualityCheckTaskDao;

    /**
     * 检查任务分页列表。
     *
     * <p>GET /api/form/quality/check-tasks/page?pageNum=&pageSize=&checkMode=&status=</p>
     *
     * <p>2026-09-12：新增 status 服务端筛选 —— 原先前端只对「当前页」做内存过滤，
     * 执行中的任务若不在当前页就筛不出来（列表显示空）。</p>
     */
    @GetMapping("/page")
    public ApiResponse<Map<String, Object>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String checkMode,
            @RequestParam(required = false) String status) {
        int offset = (pageNum - 1) * pageSize;
        String mode = (checkMode == null || checkMode.isEmpty()) ? null : checkMode;
        String st = (status == null || status.isEmpty()) ? null : status;
        List<QualityCheckTask> list = qualityCheckTaskDao.findByPage(mode, st, offset, pageSize);
        int total = qualityCheckTaskDao.count(mode, st);
        Map<String, Object> data = new HashMap<>();
        data.put("list", list == null ? new java.util.ArrayList<>() : list);
        data.put("total", total);
        return ApiResponse.success(data);
    }
}
