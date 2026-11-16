package avicit.form.chatbi.rest;

import avicit.form.chatbi.dao.ChatBiMetricIssueDao;
import avicit.form.chatbi.dao.ChatBiMetricPlanBalanceDao;
import avicit.form.chatbi.dao.ChatBiMetricPlanCompleteDao;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 指标数据服务（正式接口，非 mock）。
 *
 * <p>4 个指标全部由 LCQD 下的指标数据表提供，ChatBI 通过 HTTP 调用：
 * issue-done-rate / issue-trend / plan-complete / plan-balance。</p>
 *
 * <p>返回统一为 columns/rows 二维表；指标平台接入时可替换为真实平台地址。</p>
 */
@RestController("chatBiMetricDataController")
@RequestMapping("/api/form/chatbi-metric-data")
public class ChatBiMetricDataController {

    private static final String ISSUE_CODE = "ISSUE_DONE_RATE";

    private final ChatBiMetricIssueDao issueDao;
    private final ChatBiMetricPlanCompleteDao planCompleteDao;
    private final ChatBiMetricPlanBalanceDao planBalanceDao;

    public ChatBiMetricDataController(ChatBiMetricIssueDao issueDao,
                                      ChatBiMetricPlanCompleteDao planCompleteDao,
                                      ChatBiMetricPlanBalanceDao planBalanceDao) {
        this.issueDao = issueDao;
        this.planCompleteDao = planCompleteDao;
        this.planBalanceDao = planBalanceDao;
    }

    @GetMapping("/issue-done-rate")
    public Object issueDoneRate(@RequestParam(required = false) String month) {
        String period = resolveMonth(month, issueDao.findLatestPeriod(ISSUE_CODE));
        Map<String, Object> row = issueDao.findByPeriod(ISSUE_CODE, period);
        if (row == null) {
            return error("无现场问题指标数据: " + period);
        }
        List<List<Object>> rows = new ArrayList<>();
        rows.add(Arrays.asList(period, row.get("rate")));
        return table(Arrays.asList("月份", "完成率"), rows);
    }

    @GetMapping("/issue-trend")
    public Object issueTrend(@RequestParam(required = false) String month) {
        String end = resolveMonth(month, issueDao.findLatestPeriod(ISSUE_CODE));
        List<Map<String, Object>> recent = issueDao.findRecent(ISSUE_CODE, end, 6);
        if (recent == null || recent.isEmpty()) {
            return error("无现场问题趋势数据: " + end);
        }
        Collections.reverse(recent);
        List<List<Object>> rows = new ArrayList<>();
        for (Map<String, Object> r : recent) {
            rows.add(Arrays.asList(r.get("period"), r.get("rate")));
        }
        return table(Arrays.asList("月份", "完成率"), rows);
    }

    @GetMapping("/plan-complete")
    public Object planComplete(@RequestParam(required = false) String month) {
        String period = resolveMonth(month, planCompleteDao.findLatestPeriod());
        List<Map<String, Object>> data = planCompleteDao.findByPeriod(period);
        if (data == null || data.isEmpty()) {
            period = planCompleteDao.findLatestPeriod();
            data = planCompleteDao.findByPeriod(period);
        }
        if (data == null || data.isEmpty()) {
            return error("无车间计划完成率数据: " + period);
        }
        List<List<Object>> rows = new ArrayList<>();
        for (Map<String, Object> r : data) {
            rows.add(Arrays.asList(r.get("workshop"), r.get("rigidRate"), r.get("breakRate")));
        }
        return table(Arrays.asList("车间", "刚性计划完成率", "断线计划完成率"), rows);
    }

    @GetMapping("/plan-balance")
    public Object planBalance() {
        List<Map<String, Object>> records = planBalanceDao.findAll();
        if (records == null || records.isEmpty()) {
            return error("计划均衡数据为空");
        }
        List<String> columns = new ArrayList<>(records.get(0).keySet());
        List<List<Object>> rows = new ArrayList<>();
        for (Map<String, Object> record : records) {
            rows.add(new ArrayList<>(record.values()));
        }
        return table(columns, rows);
    }

    private static Map<String, Object> table(List<String> columns, List<List<Object>> rows) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("columns", columns);
        body.put("rows", rows);
        return body;
    }

    private static Map<String, Object> error(String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", 404);
        body.put("message", message);
        return body;
    }

    private static String resolveMonth(String month, String latest) {
        if (month != null && month.matches("\\d{4}-\\d{2}")) {
            return month;
        }
        if (latest != null && latest.matches("\\d{4}-\\d{2}")) {
            return latest;
        }
        return YearMonth.now().toString();
    }
}
