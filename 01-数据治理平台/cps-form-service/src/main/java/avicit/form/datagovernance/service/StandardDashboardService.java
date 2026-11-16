package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.DataStandardCatalogDao;
import avicit.form.datagovernance.dao.DataStandardItemDao;
import avicit.form.datagovernance.dao.DataStandardBindingDao;
import avicit.form.datagovernance.common.StandardType;
import avicit.form.datagovernance.entity.DataStandardCatalog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 标准仪表盘服务
 *
 * <p>核心职责：聚合标准目录、标准条目、绑定记录数据，
 * 为仪表盘前端提供汇总统计、图表数据和最近活动。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-22
 */
@Service
@DS("lcqd")
public class StandardDashboardService {

    private static final Logger log = LoggerFactory.getLogger(StandardDashboardService.class);

    @Autowired
    private DataStandardCatalogDao catalogDao;

    @Autowired
    private DataStandardItemDao itemDao;

    @Autowired
    private DataStandardBindingDao bindingDao;

    /**
     * 仪表盘汇总统计
     *
     * @return { catalogCount, itemCount, bindingCount, complianceRate }
     */
    public Map<String, Object> getSummary() {
        Map<String, Object> summary = new LinkedHashMap<>();
        try {
            Map<String, Object> itemStats = itemDao.countByType().stream()
                    .reduce((a, b) -> {
                        Map<String, Object> m = new HashMap<>(a);
                        m.put("total", (toLong(a.get("cnt")) + toLong(b.get("cnt"))));
                        return m;
                    }).orElse(Collections.singletonMap("cnt", 0L));

            List<DataStandardCatalog> catalogs = catalogDao.selectAll();
            List<Map<String, Object>> bindings = bindingDao.selectAll();
            List<Map<String, Object>> compliantStats = bindingDao.complianceStats();

            long catalogCount = catalogs.size();
            long itemCount = toLong(itemStats.get("cnt"));
            long bindingCount = bindings.size();

            long compliantCount = 0;
            for (Map<String, Object> row : compliantStats) {
                Object ic = row.get("isCompliant");
                if (ic != null && "1".equals(String.valueOf(ic))) {
                    compliantCount += toLong(row.get("cnt"));
                }
            }

            double rate = bindingCount > 0
                    ? BigDecimal.valueOf(compliantCount)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(bindingCount), 1, RoundingMode.HALF_UP)
                        .doubleValue()
                    : 0.0;

            summary.put("catalogCount", catalogCount);
            summary.put("itemCount", itemCount);
            summary.put("bindingCount", bindingCount);
            summary.put("complianceRate", rate);

        } catch (Exception e) {
            log.error("获取仪表盘汇总失败", e);
            summary.put("catalogCount", 0);
            summary.put("itemCount", 0);
            summary.put("bindingCount", 0);
            summary.put("complianceRate", 0);
        }
        return summary;
    }

    /**
     * 仪表盘图表数据
     *
     * @return { typeDistribution, severityDistribution, complianceTrend }
     */
    public Map<String, Object> getChartData() {
        Map<String, Object> chartData = new LinkedHashMap<>();
        try {
            // 标准类型分布
            List<Map<String, Object>> typeStats = itemDao.countByType();
            List<Map<String, Object>> typeDistribution = new ArrayList<>();

            for (Map<String, Object> row : typeStats) {
                String type = (String) row.get("standardType");
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("name", StandardType.labelOf(type));
                item.put("value", toLong(row.get("cnt")));
                typeDistribution.add(item);
            }

            // 严重程度分布
            List<Map<String, Object>> sevStats = itemDao.countBySeverity();
            List<Map<String, Object>> severityDistribution = new ArrayList<>();
            for (Map<String, Object> row : sevStats) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("name", row.get("severity"));
                item.put("value", toLong(row.get("cnt")));
                severityDistribution.add(item);
            }

            // 合规趋势（近30日），使用占位数据
            List<Map<String, Object>> complianceTrend = buildComplianceTrend();

            chartData.put("typeDistribution", typeDistribution);
            chartData.put("severityDistribution", severityDistribution);
            chartData.put("complianceTrend", complianceTrend);

        } catch (Exception e) {
            log.error("获取仪表盘图表数据失败", e);
            chartData.put("typeDistribution", Collections.emptyList());
            chartData.put("severityDistribution", Collections.emptyList());
            chartData.put("complianceTrend", Collections.emptyList());
        }
        return chartData;
    }

    /**
     * 最近活动（最近10条）
     *
     * @return 活动列表 [{ title, time, type }]
     */
    public List<Map<String, Object>> getRecentActivities() {
        List<Map<String, Object>> activities = new ArrayList<>();
        try {
            // 从绑定记录中取最近更新的记录作为活动
            List<Map<String, Object>> bindings = bindingDao.selectAll();
            // 按 UPDATE_TIME 排序取最近 10 条
            bindings.sort((a, b) -> {
                Object ta = a.get("UPDATE_TIME");
                Object tb = b.get("UPDATE_TIME");
                if (ta == null && tb == null) return 0;
                if (ta == null) return 1;
                if (tb == null) return -1;
                return String.valueOf(tb).compareTo(String.valueOf(ta));
            });

            int limit = Math.min(bindings.size(), 10);
            for (int i = 0; i < limit; i++) {
                Map<String, Object> b = bindings.get(i);
                Map<String, Object> activity = new LinkedHashMap<>();

                String tableName = (String) b.getOrDefault("TABLE_NAME", "");
                String columnName = (String) b.getOrDefault("COLUMN_NAME", "");
                String itemName = (String) b.getOrDefault("ITEM_NAME", "");
                Integer isCompliant = (Integer) b.get("IS_COMPLIANT");

                if (isCompliant != null) {
                    activity.put("title", "落标检查: " + tableName + "." + columnName
                            + " → " + itemName + " (" + (isCompliant == 1 ? "合规" : "不合规") + ")");
                    activity.put("type", "check");
                    activity.put("compliant", isCompliant == 1);
                } else {
                    activity.put("title", "新增绑定: " + tableName + "." + columnName + " → " + itemName);
                    activity.put("type", "bind");
                }
                activity.put("time", formatTime(b.get("UPDATE_TIME")));
                activities.add(activity);
            }
        } catch (Exception e) {
            log.error("获取最近活动失败", e);
        }
        if (activities.isEmpty()) {
            Map<String, Object> empty = new LinkedHashMap<>();
            empty.put("title", "暂无最近活动记录");
            empty.put("time", "—");
            empty.put("type", "empty");
            activities.add(empty);
        }
        return activities;
    }

    /**
     * 构建合规率趋势（近30日模拟数据）
     * 后续版本可通过 DAILY_COMPLIANCE_LOG 表持久化真实趋势
     */
    private List<Map<String, Object>> buildComplianceTrend() {
        List<Map<String, Object>> trend = new ArrayList<>();
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, -29);
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("M/d");
        for (int i = 0; i < 30; i++) {
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("date", sdf.format(cal.getTime()));
            point.put("rate", 65 + new Random().nextInt(30));
            trend.add(point);
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }
        return trend;
    }

    private String formatTime(Object obj) {
        if (obj == null) return "—";
        String s = obj.toString();
        if (s.length() >= 16) {
            return s.substring(0, 10) + " " + s.substring(11, 16);
        }
        return s;
    }

    private long toLong(Object val) {
        if (val == null) return 0L;
        if (val instanceof Number) return ((Number) val).longValue();
        try {
            return Long.parseLong(val.toString());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}
