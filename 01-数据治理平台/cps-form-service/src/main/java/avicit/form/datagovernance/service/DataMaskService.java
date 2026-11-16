package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.entity.DataMaskPolicy;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据脱敏执行服务
 *
 * <p>在数据预览、API 调度等下游场景中，根据列分级信息与脱敏策略对查询结果执行脱敏。</p>
 *
 * <p>处理流程：</p>
 * <ol>
 *   <li>查询目标表各列的分级编码（GRADE_CODE）</li>
 *   <li>根据 GRADE_CODE 查找启用的脱敏策略（DataMaskPolicyService.findByGradeCode）</li>
 *   <li>按 MASK_TYPE 对字符串值执行脱敏：FULL_MASK / PARTIAL_MASK / CHAR_REPLACE</li>
 * </ol>
 *
 * <p>容错策略：</p>
 * <ul>
 *   <li>分级结果表不存在或无数据 → 原值返回</li>
 *   <li>列无分级信息或无策略 → 原值返回</li>
 *   <li>非字符串类型值（数字、日期等）→ 原值返回</li>
 *   <li>MASK_CONFIG 解析失败 → 原值返回</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Service
@DS("lcqd")
public class DataMaskService {

    private static final Logger log = LoggerFactory.getLogger(DataMaskService.class);

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataMaskPolicyService dataMaskPolicyService;

    /**
     * 对查询结果集执行脱敏处理。
     *
     * <p>根据表名查询各列分级编码，再按脱敏策略对每列的字符串值执行脱敏。
     * 原列表会被原地修改并返回。</p>
     *
     * @param data      查询结果集，每行一个 Map（key=列名，value=列值）
     * @param tableName 表名，用于查询列分级信息
     * @return 脱敏后的结果集（与入参同一对象）
     */
    public List<Map<String, Object>> applyMasking(List<Map<String, Object>> data, String tableName) {
        if (data == null || data.isEmpty() || tableName == null || tableName.trim().isEmpty()) {
            return data;
        }

        // 查询列 → 分级编码映射
        Map<String, String> columnGradeMap = loadColumnGradeCodes(tableName);
        if (columnGradeMap.isEmpty()) {
            log.debug("脱敏跳过：表 {} 无列分级信息，原值返回", tableName);
            return data;
        }

        // 列 → 脱敏策略缓存（避免重复查询）
        Map<String, DataMaskPolicy> columnPolicyCache = new HashMap<>();

        for (Map<String, Object> row : data) {
            if (row == null) {
                continue;
            }
            for (Map.Entry<String, Object> entry : row.entrySet()) {
                String columnName = entry.getKey();
                Object value = entry.getValue();
                if (value == null) {
                    continue;
                }
                // 仅对字符串类型值脱敏
                if (!(value instanceof String)) {
                    continue;
                }

                DataMaskPolicy policy = columnPolicyCache.get(columnName);
                if (policy == null && !columnPolicyCache.containsKey(columnName)) {
                    String gradeCode = columnGradeMap.get(columnName.toUpperCase());
                    if (gradeCode == null || gradeCode.trim().isEmpty()) {
                        columnPolicyCache.put(columnName, null);
                        continue;
                    }
                    try {
                        policy = dataMaskPolicyService.findByGradeCode(gradeCode);
                    } catch (Exception e) {
                        log.warn("脱敏策略查询失败: gradeCode={}, error={}", gradeCode, e.getMessage());
                        policy = null;
                    }
                    columnPolicyCache.put(columnName, policy);
                }

                if (policy == null) {
                    continue;
                }
                // findByGradeCode 已过滤 ENABLED='Y'，二次校验防御
                if (!"Y".equalsIgnoreCase(policy.getEnabled())) {
                    continue;
                }

                try {
                    Object masked = maskValue(value, policy.getMaskType(), policy.getMaskConfig());
                    entry.setValue(masked);
                } catch (Exception e) {
                    log.warn("脱敏执行失败: column={}, maskType={}, error={}",
                            columnName, policy.getMaskType(), e.getMessage());
                    // 脱敏失败时原值保留
                }
            }
        }
        return data;
    }

    /**
     * 对单个值执行脱敏。
     *
     * @param value      原始值（非 null）
     * @param maskType   脱敏类型：FULL_MASK / PARTIAL_MASK / CHAR_REPLACE
     * @param maskConfig 脱敏配置 JSON 字符串，例如 {"prefixKeep":3,"suffixKeep":4,"maskChar":"*"}
     * @return 脱敏后的值
     */
    public Object maskValue(Object value, String maskType, String maskConfig) {
        if (value == null) {
            return null;
        }
        if (maskType == null || maskType.trim().isEmpty()) {
            return value;
        }
        String str = value.toString();

        switch (maskType.trim().toUpperCase()) {
            case "FULL_MASK":
                return "***";

            case "PARTIAL_MASK": {
                MaskConfig cfg = parseMaskConfig(maskConfig);
                int prefixKeep = cfg.prefixKeep;
                int suffixKeep = cfg.suffixKeep;
                char maskChar = cfg.maskChar;
                return partialMask(str, prefixKeep, suffixKeep, maskChar);
            }

            case "CHAR_REPLACE": {
                // 保留首尾各 1 字符，中间替换为 *
                MaskConfig cfg = parseMaskConfig(maskConfig);
                char maskChar = cfg.maskChar;
                if (str.length() <= 2) {
                    // 长度不足时全部掩码
                    return repeat(maskChar, Math.max(str.length(), 1));
                }
                int len = str.length();
                return str.charAt(0) + repeat(maskChar, len - 2) + str.charAt(len - 1);
            }

            default:
                log.warn("未知脱敏类型: {}，原值返回", maskType);
                return value;
        }
    }

    /**
     * 部分掩码：保留前 prefixKeep 和后 suffixKeep 个字符，中间用掩码字符填充。
     */
    private String partialMask(String str, int prefixKeep, int suffixKeep, char maskChar) {
        int len = str.length();
        if (len == 0) {
            return "";
        }
        if (prefixKeep < 0) prefixKeep = 0;
        if (suffixKeep < 0) suffixKeep = 0;

        // 当保留长度之和大于等于原长度时，全部掩码（避免泄露原值）
        if (prefixKeep + suffixKeep >= len) {
            return repeat(maskChar, len);
        }

        StringBuilder sb = new StringBuilder(len);
        if (prefixKeep > 0) {
            sb.append(str, 0, prefixKeep);
        }
        sb.append(repeat(maskChar, len - prefixKeep - suffixKeep));
        if (suffixKeep > 0) {
            sb.append(str, len - suffixKeep, len);
        }
        return sb.toString();
    }

    private String repeat(char ch, int count) {
        if (count <= 0) return "";
        char[] arr = new char[count];
        java.util.Arrays.fill(arr, ch);
        return new String(arr);
    }

    /**
     * 解析 MASK_CONFIG JSON。
     * 容错：解析失败或字段缺失时使用默认值（prefixKeep=2, suffixKeep=2, maskChar='*'）。
     */
    private MaskConfig parseMaskConfig(String maskConfig) {
        MaskConfig cfg = new MaskConfig();
        if (maskConfig == null || maskConfig.trim().isEmpty()) {
            return cfg;
        }
        try {
            Map<String, Object> json = OBJECT_MAPPER.readValue(maskConfig, Map.class);
            Object prefix = json.get("prefixKeep");
            Object suffix = json.get("suffixKeep");
            Object mc = json.get("maskChar");
            if (prefix instanceof Number) {
                cfg.prefixKeep = ((Number) prefix).intValue();
            }
            if (suffix instanceof Number) {
                cfg.suffixKeep = ((Number) suffix).intValue();
            }
            if (mc != null) {
                String s = String.valueOf(mc);
                if (!s.isEmpty()) {
                    cfg.maskChar = s.charAt(0);
                }
            }
        } catch (Exception e) {
            log.warn("MASK_CONFIG 解析失败，使用默认值: config={}, error={}", maskConfig, e.getMessage());
        }
        return cfg;
    }

    private static class MaskConfig {
        int prefixKeep = 2;
        int suffixKeep = 2;
        char maskChar = '*';
    }

    /**
     * 查询表各列的分级编码（GRADE_CODE）。
     *
     * <p>说明：列级 GRADE_CODE 的权威来源是 CLASSIFICATION_SCAN_RESULT 表
     * （MATCHED_GRADE / CONFIRMED_GRADE 列）。COLUMN_BUSINESS_META 表仅存储
     * SENSITIVE_LEVEL（中文描述），不含 GRADE_CODE 字段。</p>
     *
     * <p>优先取确认后的 CONFIRMED_GRADE，回退到扫描匹配的 MATCHED_GRADE。</p>
     *
     * @param tableName 表名
     * @return Map：列名（大写）→ GRADE_CODE；表不存在或无数据时返回空 Map
     */
    private Map<String, String> loadColumnGradeCodes(String tableName) {
        Map<String, String> result = new HashMap<>();
        String sql = "SELECT COLUMN_NAME AS \"COL\", "
                + "COALESCE(NULLIF(TRIM(CONFIRMED_GRADE), ''), MATCHED_GRADE) AS \"GRADE_CODE\" "
                + "FROM DG_CLASSIFICATION_SCAN_RESULT "
                + "WHERE TABLE_NAME = ? "
                + "AND COALESCE(NULLIF(TRIM(CONFIRMED_GRADE), ''), MATCHED_GRADE) IS NOT NULL "
                + "AND TRIM(COALESCE(NULLIF(TRIM(CONFIRMED_GRADE), ''), MATCHED_GRADE)) <> ''";
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, tableName);
            for (Map<String, Object> row : rows) {
                Object colObj = row.get("COL");
                Object gradeObj = row.get("GRADE_CODE");
                if (colObj == null || gradeObj == null) {
                    continue;
                }
                String col = colObj.toString().toUpperCase();
                String grade = gradeObj.toString().trim();
                if (!grade.isEmpty()) {
                    // 优先保留已确认的分级，避免被未确认结果覆盖
                    result.putIfAbsent(col, grade);
                }
            }
        } catch (Exception e) {
            log.warn("查询列分级信息失败（表可能不存在）: tableName={}, error={}", tableName, e.getMessage());
        }
        return result;
    }
}
