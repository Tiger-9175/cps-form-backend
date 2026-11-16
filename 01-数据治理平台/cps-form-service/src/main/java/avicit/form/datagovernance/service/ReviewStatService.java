package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@DS("lcqd")
public class ReviewStatService {

    private static final Logger log = LoggerFactory.getLogger(ReviewStatService.class);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 获取QualityTrend。
     *
     * @return List<Map<String, Object>> 结果列表
     */
    public List<Map<String, Object>> getQualityTrend() {
        try {
            String sql = "SELECT TRUNC(t.FOUND_TIME, 'IW') AS \"week\", " +
                    "COUNT(*) AS \"totalIssues\", " +
                    "SUM(CASE WHEN t.STATUS = 'OPEN' THEN 1 ELSE 0 END) AS \"openCount\", " +
                    "SUM(CASE WHEN t.STATUS = 'FIXED' THEN 1 ELSE 0 END) AS \"fixedCount\" " +
                    "FROM DG_QUALITY_ISSUE t WHERE t.FOUND_TIME >= ADD_MONTHS(SYSDATE, -3) " +
                    "GROUP BY TRUNC(t.FOUND_TIME, 'IW') ORDER BY \"week\"";
            return jdbcTemplate.queryForList(sql);
        } catch (Exception e) {
            log.warn("获取质量趋势失败: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * 获取ChangeStats。
     *
     * @return Map<String, Object> 结果键值对
     */
    public Map<String, Object> getChangeStats() {
        try {
            Map<String, Object> result = new HashMap<>();
            String sql = "SELECT NVL(SUM(ADDED_COUNT), 0) AS \"added\", " +
                    "NVL(SUM(MODIFIED_COUNT), 0) AS \"modified\", " +
                    "NVL(SUM(DELETED_COUNT), 0) AS \"deleted\" " +
                    "FROM DG_REVIEW_RECORD WHERE REVIEW_DATE >= TRUNC(SYSDATE) - 7";
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
            if (!rows.isEmpty()) {
                Map<String, Object> row = rows.get(0);
                result.put("added", ((Number) row.getOrDefault("added", 0)).intValue());
                result.put("modified", ((Number) row.getOrDefault("modified", 0)).intValue());
                result.put("deleted", ((Number) row.getOrDefault("deleted", 0)).intValue());
            } else {
                result.put("added", 0);
                result.put("modified", 0);
                result.put("deleted", 0);
            }
            return result;
        } catch (Exception e) {
            log.warn("获取变更统计失败: {}", e.getMessage());
            Map<String, Object> fallback = new HashMap<>();
            fallback.put("added", 0);
            fallback.put("modified", 0);
            fallback.put("deleted", 0);
            return fallback;
        }
    }

    /**
     * 获取AlertStats。
     *
     * @return Map<String, Object> 结果键值对
     */
    public Map<String, Object> getAlertStats() {
        try {
            Map<String, Object> result = new HashMap<>();
            String sql = "SELECT " +
                    "SUM(CASE WHEN REVIEW_STATUS = 'PENDING' THEN 1 ELSE 0 END) AS \"pending\", " +
                    "SUM(CASE WHEN REVIEW_STATUS = 'APPROVED' THEN 1 ELSE 0 END) AS \"approved\", " +
                    "SUM(CASE WHEN REVIEW_STATUS = 'REJECTED' THEN 1 ELSE 0 END) AS \"rejected\" " +
                    "FROM DG_REVIEW_RECORD WHERE REVIEW_DATE >= TRUNC(SYSDATE) - 30";
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
            if (!rows.isEmpty()) {
                Map<String, Object> row = rows.get(0);
                result.put("pending", ((Number) row.getOrDefault("pending", 0)).intValue());
                result.put("approved", ((Number) row.getOrDefault("approved", 0)).intValue());
                result.put("rejected", ((Number) row.getOrDefault("rejected", 0)).intValue());
            } else {
                result.put("pending", 0);
                result.put("approved", 0);
                result.put("rejected", 0);
            }
            return result;
        } catch (Exception e) {
            log.warn("获取告警统计失败: {}", e.getMessage());
            Map<String, Object> fallback = new HashMap<>();
            fallback.put("pending", 0);
            fallback.put("approved", 0);
            fallback.put("rejected", 0);
            return fallback;
        }
    }
}
