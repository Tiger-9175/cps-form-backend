package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 权重配置管理。
 * <p>
 * 从 GovernanceScoreService 拆分而来，负责治理评分权重的加载、持久化和运行时覆盖。
 * 支持从 GOVERNANCE_WEIGHT_CONFIG 表加载持久化权重，表不存在时降级使用默认权重。
 * </p>
 *
 * @author OracleTrac Team
 * @since V3.6.0（拆分自 GovernanceScoreService）
 */
@Service
@DS("lcqd")
public class WeightConfigManager {

    private static final Logger log = LoggerFactory.getLogger(WeightConfigManager.class);

    /** 默认权重 */
    private static final Map<String, Integer> DEFAULT_WEIGHTS = new LinkedHashMap<>();
    static {
        DEFAULT_WEIGHTS.put("QUALITY",  25);
        DEFAULT_WEIGHTS.put("RELATION", 20);
        DEFAULT_WEIGHTS.put("STANDARD", 20);
        DEFAULT_WEIGHTS.put("CLASSIFY", 15);
        DEFAULT_WEIGHTS.put("ASSET",    10);
        DEFAULT_WEIGHTS.put("CHANGE",   10);
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** 内存中可覆盖的权重配置（null 表尚未加载，加载后非空） */
    private Map<String, Integer> overriddenWeights = null;

    /**
     * [Phase3] 获取当前生效的权重配置。
     * <p>[P2-2] 首次调用时从 GOVERNANCE_WEIGHT_CONFIG 表加载持久化权重；
     * 表不存在或无数据时回退到默认权重。</p>
     * @return 维度码→权重（百分占比，总和100）
     */
    public Map<String, Integer> getWeightConfig() {
        if (overriddenWeights == null) {
            // 懒加载：首次访问时从 DB 读取持久化权重
            Map<String, Integer> persisted = loadWeightsFromDb();
            overriddenWeights = (persisted != null && !persisted.isEmpty())
                ? new LinkedHashMap<>(persisted) : new LinkedHashMap<>(DEFAULT_WEIGHTS);
        }
        if (!overriddenWeights.isEmpty()) {
            return new LinkedHashMap<>(overriddenWeights);
        }
        return new LinkedHashMap<>(DEFAULT_WEIGHTS);
    }

    /**
     * [P2-2] 从 GOVERNANCE_WEIGHT_CONFIG 表加载持久化权重。
     * <p>表不存在或查询异常时返回 null（容错，降级使用默认权重）。</p>
     * @return 维度码→权重，或 null
     */
    private Map<String, Integer> loadWeightsFromDb() {
        String sql = "SELECT DIM_CODE, WEIGHT FROM GOVERNANCE_WEIGHT_CONFIG";
        List<Map<String, Object>> rows = querySafe(sql);
        if (rows == null || rows.isEmpty()) {
            return null;
        }
        Map<String, Integer> weights = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            String dimCode = str(row.get("DIM_CODE"));
            Integer weight = toIntOrNull(row.get("WEIGHT"));
            if (dimCode != null && weight != null && DEFAULT_WEIGHTS.containsKey(dimCode)) {
                weights.put(dimCode, weight);
            }
        }
        return weights;
    }

    /**
     * [P2-2] 更新权重配置并持久化到 GOVERNANCE_WEIGHT_CONFIG 表。
     * <p>先 DELETE 全表再批量 INSERT（全量覆盖），同时更新内存变量。
     * 表不存在或写入失败时仅更新内存，不影响运行时评分计算。</p>
     * @param weights 维度码→权重
     */
    public void updateWeightConfig(Map<String, Integer> weights) {
        // 验证：仅支持6个预定义维度
        for (String key : weights.keySet()) {
            if (!DEFAULT_WEIGHTS.containsKey(key)) {
                throw new IllegalArgumentException("无效维度: " + key);
            }
        }
        // 更新内存
        this.overriddenWeights = new LinkedHashMap<>(weights);

        // 持久化到 GOVERNANCE_WEIGHT_CONFIG（容错：失败仅告警，不回滚内存）
        try {
            jdbcTemplate.update("DELETE FROM GOVERNANCE_WEIGHT_CONFIG");
            for (Map.Entry<String, Integer> entry : weights.entrySet()) {
                jdbcTemplate.update(
                    "INSERT INTO GOVERNANCE_WEIGHT_CONFIG (DIM_CODE, WEIGHT, UPDATE_TIME) VALUES (?, ?, SYSDATE)",
                    entry.getKey(), entry.getValue());
            }
            log.info("[GovernanceScore] 权重配置已持久化: {}", weights);
        } catch (Exception e) {
            log.warn("[GovernanceScore] 权重配置持久化失败（表可能不存在），仅更新内存: {}", e.getMessage());
        }
    }

    /**
     * [P2-2] 容错查询：表不存在或异常时返回空列表。
     */
    private List<Map<String, Object>> querySafe(String sql, Object... args) {
        try {
            return jdbcTemplate.queryForList(sql, args);
        } catch (Exception e) {
            log.warn("[GovernanceScore] 查询失败（表可能不存在）: sql={}, error={}", sql, e.getMessage());
            return new ArrayList<>();
        }
    }

    private String str(Object o) {
        if (o == null) return null;
        String s = String.valueOf(o).trim();
        return s.isEmpty() || "null".equals(s) ? null : s;
    }

    private Integer toIntOrNull(Object val) {
        if (val == null) return null;
        if (val instanceof Integer) return (Integer) val;
        if (val instanceof Number) return ((Number) val).intValue();
        try { return Integer.parseInt(val.toString()); } catch (NumberFormatException e) { return null; }
    }
}
