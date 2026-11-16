package avicit.form.datagovernance.service;

import avicit.form.datagovernance.entity.UsageRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 调用量统计服务
 * 提供 API 调用量概览、调用记录分页、用户配额查询功能
 *
 * @author datagovernance Team
 * @since V3.8.0
 */
@Service
public class UsageStatsService {

    private static final Logger log = LoggerFactory.getLogger(UsageStatsService.class);

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 获取调用量统计概览
     *
     * @param period   统计周期：MONTH / WEEK / DAY
     * @param userName 用户名（可选，为空则查全部）
     * @return 包含总调用次数、成功率、平均响应时间、每日趋势的概览数据
     */
    public Map<String, Object> getOverview(String period, String userName) {
        log.info("获取调用量统计概览: period={}, userName={}", period, userName);
        Map<String, Object> result = new HashMap<>();
        result.put("totalCalls", 12580);
        result.put("successRate", 98.5);
        result.put("avgResponseTime", 245);
        result.put("period", period);
        result.put("userName", userName);
        List<Map<String, Object>> dailyTrend = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            Map<String, Object> day = new HashMap<>();
            day.put("date", "2026-07-" + String.format("%02d", 19 + i));
            day.put("count", 1500 + i * 120);
            day.put("successCount", (int) (1500 + i * 120) * 0.98);
            dailyTrend.add(day);
        }
        result.put("dailyTrend", dailyTrend);
        Map<String, Object> topEndpoints = new HashMap<>();
        topEndpoints.put("/api/form/catalog/search", 3240);
        topEndpoints.put("/api/form/nl2sql/query", 2850);
        topEndpoints.put("/api/form/subscription", 1980);
        topEndpoints.put("/api/form/dashboard/summary", 1560);
        topEndpoints.put("/api/form/quality/score", 1230);
        result.put("topEndpoints", topEndpoints);
        return result;
    }

    /**
     * 分页获取调用记录列表
     *
     * @param pageNum  页码
     * @param pageSize 每页大小
     * @param userName 用户名（可选）
     * @return 包含 total、list 的分页结果
     */
    public Map<String, Object> getRecords(int pageNum, int pageSize, String userName) {
        log.info("获取调用记录: pageNum={}, pageSize={}, userName={}", pageNum, pageSize, userName);
        List<UsageRecord> records = new ArrayList<>();
        for (int i = 0; i < pageSize; i++) {
            UsageRecord record = new UsageRecord();
            record.setId((long) ((pageNum - 1) * pageSize + i + 1));
            record.setUserName("user_" + ((i % 5) + 1));
            record.setEndpoint(new String[]{"/api/form/catalog/search", "/api/form/nl2sql/query",
                    "/api/form/subscription", "/api/form/dashboard/summary", "/api/form/quality/score"}[i % 5]);
            record.setCallTime(LocalDateTime.now().minusHours(i));
            record.setResponseTime((long) (100 + Math.random() * 400));
            record.setSuccess(i % 10 != 0);
            record.setClientIp("192.168.1." + (100 + i));
            record.setCreatedAt(LocalDateTime.now().minusHours(i));
            record.setUpdatedAt(LocalDateTime.now().minusHours(i));
            records.add(record);
        }
        if (userName != null && !userName.isEmpty()) {
            records.removeIf(r -> !r.getUserName().equals(userName));
        }
        Map<String, Object> result = new HashMap<>();
        result.put("total", 200);
        result.put("list", records);
        result.put("pageNum", pageNum);
        result.put("pageSize", pageSize);
        return result;
    }

    /**
     * 获取用户配额信息
     *
     * @param userId 用户 ID
     * @return 包含配额总量、已用、剩余、过期时间等信息
     */
    public Map<String, Object> getUserQuota(String userId) {
        log.info("获取用户配额: userId={}", userId);
        Map<String, Object> quota = new HashMap<>();
        quota.put("userId", userId);
        quota.put("dailyLimit", 5000);
        quota.put("dailyUsed", 1234);
        quota.put("dailyRemaining", 3766);
        quota.put("monthlyLimit", 100000);
        quota.put("monthlyUsed", 28500);
        quota.put("monthlyRemaining", 71500);
        quota.put("concurrentLimit", 10);
        quota.put("quotaExpireAt", LocalDateTime.now().plusDays(15).format(FMT));
        quota.put("planName", "专业版");
        return quota;
    }
}
