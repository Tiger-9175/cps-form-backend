package avicit.form.dataproduct.dashboard.application;

import avicit.form.dataproduct.dashboard.dao.DpDashboardDao;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 运营看板应用服务：汇总任务、样本、质检、成本、结算与消费方指标。
 */
@DS("lcqd")
@Service("dpDashboardService")
public class DpDashboardService {

    @Autowired
    private DpDashboardDao dashboardDao;

    public Map<String, Object> overview(Integer days, Integer top) {
        int trendDays = days == null ? 14 : Math.max(7, Math.min(30, days.intValue()));
        int topLimit = top == null ? 6 : Math.max(1, Math.min(20, top.intValue()));

        Map<String, Object> raw = dashboardDao.selectKpi();
        Map<String, Object> kpi = new LinkedHashMap<String, Object>();
        if (raw != null) {
            kpi.putAll(raw);
        }

        long qcTotal = number(kpi.get("qcReviewTotal"));
        long qcPass = number(kpi.get("qcPassTotal"));
        long qcReject = number(kpi.get("qcRejectTotal"));
        long wiAccepted = number(kpi.get("wiAccepted"));
        BigDecimal acceptedAmount = decimal(kpi.get("acceptedAmount"));
        double passRate = qcTotal > 0 ? round1(qcPass * 100.0 / qcTotal) : 0.0;
        double rejectRate = qcTotal > 0 ? round1(qcReject * 100.0 / qcTotal) : 0.0;
        double avgCost = wiAccepted > 0
                ? acceptedAmount.divide(BigDecimal.valueOf(wiAccepted), 2, RoundingMode.HALF_UP).doubleValue()
                : 0.0;
        long consumer = number(kpi.get("evalSetTotal")) + number(kpi.get("kbPackageTotal"))
                + number(kpi.get("trainingPackageTotal")) + number(kpi.get("exportSuccessTotal"));

        kpi.put("qcPassRate", passRate);
        kpi.put("qcRejectRate", rejectRate);
        kpi.put("reworkRate", rejectRate);
        kpi.put("avgCostPerAccepted", avgCost);
        kpi.put("pendingQc", number(kpi.get("wiSubmitted")));
        kpi.put("pendingAccept", number(kpi.get("wiQcPassed")));
        kpi.put("consumerDeliverables", consumer);
        kpi.put("latestEvalPassRate", round1(decimal(kpi.get("latestEvalPassRate")).doubleValue()));

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("generatedAt", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
        result.put("trendDays", trendDays);
        result.put("kpis", kpi);
        result.put("trend", dashboardDao.selectTrend(trendDays));
        result.put("taskStatus", fillCounts(dashboardDao.selectTaskStatus(), "status",
                Arrays.asList("DRAFT", "PUBLISHED", "IN_PROGRESS", "COMPLETED", "CLOSED")));
        result.put("taskTypeDist", dashboardDao.selectTaskTypeDist());
        result.put("workItemStatus", fillCounts(dashboardDao.selectWorkItemStatus(), "status",
                Arrays.asList("PENDING", "CLAIMED", "IN_PROGRESS", "SUBMITTED",
                        "QC_PASSED", "QC_REJECTED", "ACCEPTED")));
        result.put("topAnnotators", dashboardDao.selectTopAnnotators(topLimit));
        result.put("recentTasks", dashboardDao.selectRecentTasks(topLimit));
        result.put("deliverables", buildDeliverables(kpi));
        return result;
    }

    private List<Map<String, Object>> buildDeliverables(Map<String, Object> kpi) {
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        list.add(deliverable("release", "发布物", number(kpi.get("releaseTotal")),
                "已发布 " + number(kpi.get("releasePublished")) + " · 条目 " + number(kpi.get("releaseItemTotal"))));
        list.add(deliverable("eval", "评测集", number(kpi.get("evalSetTotal")),
                "用例 " + number(kpi.get("evalCaseTotal")) + " · 运行 " + number(kpi.get("evalRunTotal"))
                        + " · 最新通过率 " + formatPercent(kpi.get("latestEvalPassRate"))));
        list.add(deliverable("kb", "知识包", number(kpi.get("kbPackageTotal")),
                "已同步 " + number(kpi.get("kbSyncedTotal")) + " · Chunk " + number(kpi.get("kbChunkTotal"))));
        list.add(deliverable("training", "训练包", number(kpi.get("trainingPackageTotal")),
                "样本 " + number(kpi.get("trainingSampleTotal")) + " · Token " + number(kpi.get("trainingTokenTotal"))));
        list.add(deliverable("export", "导出任务", number(kpi.get("exportSuccessTotal")),
                "JSONL 文件导出成功 " + number(kpi.get("exportSuccessTotal")) + " 次"));
        list.add(deliverable("feedback", "反馈回流", number(kpi.get("feedbackTotal")),
                "待分诊 " + number(kpi.get("feedbackOpen")) + " · 聚类 " + number(kpi.get("feedbackClusterTotal"))));
        return list;
    }

    private Map<String, Object> deliverable(String key, String name, long value, String hint) {
        Map<String, Object> item = new LinkedHashMap<String, Object>();
        item.put("key", key);
        item.put("name", name);
        item.put("value", value);
        item.put("hint", hint);
        return item;
    }

    private List<Map<String, Object>> fillCounts(List<Map<String, Object>> rows, String key,
                                                 List<String> order) {
        Map<String, Long> counts = new LinkedHashMap<String, Long>();
        for (String item : order) {
            counts.put(item, 0L);
        }
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                Object value = row.get(key);
                if (value != null) {
                    counts.put(String.valueOf(value), number(row.get("cnt")));
                }
            }
        }
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        for (Map.Entry<String, Long> entry : counts.entrySet()) {
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("status", entry.getKey());
            item.put("cnt", entry.getValue());
            list.add(item);
        }
        return list;
    }

    private long number(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return new BigDecimal(String.valueOf(value).trim()).longValue();
        } catch (Exception e) {
            return 0L;
        }
    }

    private BigDecimal decimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        try {
            String text = String.valueOf(value).trim();
            return text.isEmpty() ? BigDecimal.ZERO : new BigDecimal(text);
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    private double round1(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    private String formatPercent(Object value) {
        return BigDecimal.valueOf(decimal(value).doubleValue())
                .setScale(1, RoundingMode.HALF_UP).toPlainString() + "%";
    }
}
