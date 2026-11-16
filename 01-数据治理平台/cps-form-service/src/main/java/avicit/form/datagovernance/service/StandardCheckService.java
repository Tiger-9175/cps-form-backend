package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.common.SqlIdentifierValidator;
import avicit.form.datagovernance.common.StandardType;
import avicit.form.datagovernance.dto.DataStandardItemVO;
import avicit.form.datagovernance.dao.DataStandardBindingDao;
import avicit.form.datagovernance.dao.DataStandardItemDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 落标检查引擎服务
 *
 * <p>核心职责：根据已绑定的标准条目，对实际数据表/列执行合规检查，
 * 生成检查SQL，执行并更新绑定记录中的合规状态与检查结果。</p>
 *
 * <p>检查维度（按 {@link StandardType} 统一枚举，共 11 种）：
 * <ul>
 *   <li>NAMING —— 命名规范（列名）</li>
 *   <li>FORMAT —— 格式约束（列类型 + 数据格式正则）</li>
 *   <li>LENGTH —— 长度约束（数据长度范围）</li>
 *   <li>DOMAIN —— 值域约束（枚举值域或数值范围）</li>
 *   <li>NULLABLE —— 空值约束（列可空性）</li>
 *   <li>UNIQUE —— 唯一性（列值去重）</li>
 *   <li>DEFAULT —— 默认值（列默认值）</li>
 *   <li>PRECISION —— 精度约束（数值精度/小数位）</li>
 *   <li>RELATION —— 外键/引用（列外键约束）</li>
 *   <li>BUSINESS —— 业务含义（人工核对，不自动检查）</li>
 *   <li>CUSTOM —— 自定义规则（正则校验列值）</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-22
 */
@Service
@DS("lcqd")
public class StandardCheckService {

    private static final Logger log = LoggerFactory.getLogger(StandardCheckService.class);

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private DataStandardBindingDao bindingDao;

    @Autowired
    private DataStandardItemDao itemDao;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 「表名(大写)|表空间(大写)」→ 真实 owner 缓存。
     *
     * <p><b>为什么必须有它</b>：标准绑定只登记「表名 + 表空间」，而业务表都在
     * {@code CPS5ALL} / {@code CPS_MDS} 下、不在治理 schema {@code DATA_GOVERNANCE} 下。
     * 直接拼 {@code SELECT ... FROM MDS_ITEM} 会按会话当前 schema 解析 → {@code ORA-00942}，
     * 于是所有数据值类检查（长度/值域/唯一/正则/范围）全部报「检查异常」。
     * 必须先用 owner 限定表名，写法与 {@code QualityCheckService.schemaOf} 保持一致。</p>
     */
    private final Map<String, String> ownerCache = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * 解析表所属真实 owner：优先用「表名 + 表空间」精确定位，再退化到受控 schema 内的表名匹配。
     *
     * @return 大写 owner；解析不到返回 {@code null}
     */
    private String resolveOwner(String tableName, String tablespaceName) {
        if (tableName == null || tableName.trim().isEmpty()) {
            return null;
        }
        String t = tableName.trim().toUpperCase();
        String ts = tablespaceName == null ? "" : tablespaceName.trim().toUpperCase();
        String cacheKey = t + "|" + ts;
        String cached = ownerCache.get(cacheKey);
        if (cached != null) {
            return cached.isEmpty() ? null : cached;
        }

        String owner = null;
        try {
            List<String> owners;
            if (!ts.isEmpty()) {
                owners = jdbcTemplate.queryForList(
                        "SELECT OWNER FROM ALL_TABLES WHERE TABLE_NAME = ? AND TABLESPACE_NAME = ? "
                                + "AND ROWNUM <= 1", String.class, t, ts);
                if (owners.isEmpty()) {
                    owners = jdbcTemplate.queryForList(
                            "SELECT OWNER FROM ALL_TABLES WHERE TABLE_NAME = ? "
                                    + "AND UPPER(TABLESPACE_NAME) = ? AND ROWNUM <= 1", String.class, t, ts);
                }
            } else {
                owners = java.util.Collections.emptyList();
            }
            if (owners.isEmpty()) {
                owners = jdbcTemplate.queryForList(
                        "SELECT OWNER FROM ALL_TABLES WHERE TABLE_NAME = ? "
                                + "AND (OWNER LIKE 'CPS%' OR OWNER IN ('LCQD', 'DATAGOV')) "
                                + "AND TABLE_NAME NOT LIKE 'DG\\_%' ESCAPE '\\' "
                                + "AND TABLE_NAME NOT LIKE 'RS\\_%' ESCAPE '\\' "
                                + "AND ROWNUM <= 1", String.class, t);
            }
            if (!owners.isEmpty()) {
                owner = owners.get(0) == null ? null : owners.get(0).trim().toUpperCase();
            }
        } catch (Exception e) {
            log.warn("解析表 owner 失败, table={}, tablespace={}", tableName, tablespaceName, e);
        }

        // owner 来自 ALL_TABLES，理论上安全；仍按标识符白名单复核，避免拼进 SQL 时引入风险
        if (owner != null) {
            try {
                SqlIdentifierValidator.validate(owner);
            } catch (Exception e) {
                log.warn("解析出的 owner 非法，忽略: {}", owner);
                owner = null;
            }
        }
        ownerCache.put(cacheKey, owner == null ? "" : owner);
        return owner;
    }

    /**
     * 构造可解析的表引用：{@code OWNER."TABLE"}；owner 未解析时退化为裸表名（仅同 schema 表可命中）。
     */
    private String qualify(String tableName, String owner) {
        if (owner == null || owner.trim().isEmpty()) {
            return tableName.toUpperCase();
        }
        return owner.trim().toUpperCase() + ".\"" + tableName.toUpperCase() + "\"";
    }

    /**
     * 元数据查询（ALL_TAB_COLUMNS / ALL_CONS_COLUMNS）的 owner 过滤条件。
     * 已解析 owner 时精确匹配；否则退回原受控 schema 模糊匹配，兼容历史数据。
     */
    private String ownerFilter(String owner) {
        if (owner == null || owner.trim().isEmpty()) {
            return "(OWNER LIKE 'CPS%' OR OWNER IN ('LCQD', 'DATAGOV'))"
                    + " AND TABLE_NAME NOT LIKE 'DG\\_%' ESCAPE '\\'"
                    + " AND TABLE_NAME NOT LIKE 'RS\\_%' ESCAPE '\\'";
        }
        return "OWNER = '" + owner.trim().toUpperCase() + "'";
    }

    /**
     * 对一条绑定记录执行落标检查
     *
     * @param bindingId 绑定记录 ID
     * @return 检查结果 Map { isCompliant, result }
     */
    public Map<String, Object> checkBinding(Long bindingId) {
        log.info("开始落标检查, bindingId={}", bindingId);

        Map<String, Object> binding = bindingDao.selectById(bindingId);
        if (binding == null) {
            return kv("isCompliant", 0, "result", "绑定记录不存在");
        }

        Long itemId = toLong(binding.get("ITEM_ID"));
        if (itemId == null) {
            return kv("isCompliant", 0, "result", "绑定缺少标准条目ID");
        }

        DataStandardItemVO item = itemDao.selectById(itemId);
        if (item == null) {
            return kv("isCompliant", 0, "result", "标准条目不存在: id=" + itemId);
        }

        String tableName = (String) binding.get("TABLE_NAME");
        String columnName = (String) binding.get("COLUMN_NAME");
        String tablespaceName = (String) binding.get("TABLESPACE_NAME");
        String standardType = item.getStandardType();
        // ★ 必须先解析真实 owner：业务表不在治理 schema 下，裸表名拼 SQL 会 ORA-00942
        String owner = resolveOwner(tableName, tablespaceName);

        try {
            String checkResult = executeStandardCheck(tableName, owner, columnName, item, standardType);
            int isCompliant = checkResult.startsWith("通过") ? 1 : 2;
            String now = LocalDateTime.now().format(DTF);

            bindingDao.updateCompliant(bindingId, isCompliant, checkResult + " [" + now + "]");
            log.info("落标检查完成, bindingId={}, isCompliant={}", bindingId, isCompliant);

            return kv("isCompliant", isCompliant, "result", checkResult);
        } catch (Exception e) {
            log.error("落标检查异常, bindingId={}", bindingId, e);
            String errMsg = "检查异常: " + e.getMessage();
            bindingDao.updateCompliant(bindingId, 0, errMsg);
            return kv("isCompliant", 0, "result", errMsg);
        }
    }

    /**
     * 批量落标检查（所有绑定记录）
     *
     * @return 检查统计 { total, compliant, nonCompliant }
     */
    public Map<String, Object> checkAllBindings() {
        log.info("开始全量落标检查");

        List<Map<String, Object>> allBindings = bindingDao.selectAll();
        int total = allBindings.size();
        int compliant = 0;
        int nonCompliant = 0;

        for (Map<String, Object> binding : allBindings) {
            Long id = toLong(binding.get("ID"));
            if (id == null) continue;
            try {
                Map<String, Object> result = checkBinding(id);
                int ic = (Integer) result.getOrDefault("isCompliant", 0);
                if (ic == 1) compliant++;
                else if (ic == 2) nonCompliant++;
            } catch (Exception e) {
                log.error("批量检查单条异常, bindingId={}", id, e);
                nonCompliant++;
            }
        }

        log.info("全量落标检查完成, total={}, compliant={}, nonCompliant={}",
                total, compliant, nonCompliant);
        return kv("total", total, "compliant", compliant, "nonCompliant", nonCompliant);
    }

    /**
     * 按标准条目ID批量检查其所有绑定
     */
    public Map<String, Object> checkByItemId(Long itemId) {
        log.info("按条目落标检查, itemId={}", itemId);

        List<Map<String, Object>> bindings = bindingDao.selectByItemId(itemId);
        int total = bindings.size();
        int compliant = 0;
        int nonCompliant = 0;

        for (Map<String, Object> binding : bindings) {
            Long id = toLong(binding.get("ID"));
            if (id == null) continue;
            try {
                Map<String, Object> result = checkBinding(id);
                int ic = (Integer) result.getOrDefault("isCompliant", 0);
                if (ic == 1) compliant++;
                else if (ic == 2) nonCompliant++;
            } catch (Exception e) {
                log.error("条目检查异常, bindingId={}", id, e);
            }
        }

        return kv("total", total, "compliant", compliant, "nonCompliant", nonCompliant);
    }

    // ========== 各维度检查逻辑 ==========

    /**
     * 执行实际检查（按统一枚举 {@link StandardType} 分派）
     */
    private String executeStandardCheck(String tableName, String owner, String columnName,
                                         DataStandardItemVO item, String standardType) {
        if (standardType == null || standardType.trim().isEmpty()) {
            return "通过 - 无标准类型定义，跳过检查";
        }

        StandardType type = StandardType.fromCode(standardType);
        if (type == null) {
            return "通过 - 未知标准类型: " + standardType;
        }

        switch (type) {
            case NAMING:    return checkNaming(columnName, item);
            case FORMAT:    return checkFormat(tableName, owner, columnName, item);
            case LENGTH:    return checkLength(tableName, owner, columnName, item);
            case DOMAIN:    return checkDomain(tableName, owner, columnName, item);
            case NULLABLE:  return checkNullable(tableName, owner, columnName, item);
            case UNIQUE:    return checkUnique(tableName, owner, columnName, item);
            case DEFAULT:   return checkDefault(tableName, owner, columnName, item);
            case PRECISION: return checkPrecision(tableName, owner, columnName, item);
            case RELATION:  return checkRelation(tableName, owner, columnName, item);
            case BUSINESS:  return "通过 - 业务含义类型需人工核对，不自动检查";
            case CUSTOM:    return checkCustom(tableName, owner, columnName, item);
            default:        return "通过 - 未实现的标准类型: " + standardType;
        }
    }

    /**
     * 命名规范检查：列名是否符合标准命名约定
     */
    private String checkNaming(String columnName, DataStandardItemVO item) {
        if (columnName == null || columnName.isEmpty()) {
            return "不通过 - 列名为空";
        }

        String itemName = item.getItemName();
        String standardValue = item.getStandardValue();
        String regexPattern = item.getRegexPattern();

        // 1. 如果标准条目定义了正则，用正则检查
        if (regexPattern != null && !regexPattern.isEmpty()) {
            try {
                if (Pattern.matches(regexPattern, columnName)) {
                    return "通过 - 列名 '" + columnName + "' 符合正则规范 '" + regexPattern + "'";
                }
                return "不通过 - 列名 '" + columnName + "' 不匹配规范正则: " + regexPattern;
            } catch (Exception e) {
                return "不通过 - 正则表达式无效: " + e.getMessage();
            }
        }

        // 2. 默认检查：下划线命名 + 无特殊字符
        boolean valid = columnName.matches("^[A-Z][A-Z0-9_]*$");
        if (valid) {
            return "通过 - 列名 '" + columnName + "' 符合命名规范";
        }

        StringBuilder detail = new StringBuilder("不通过 - 列名 '")
                .append(columnName).append("' 不符合命名规范");
        if (!columnName.equals(columnName.toUpperCase())) {
            detail.append(" (应使用大写)");
        }
        if (columnName.matches(".*[^A-Z0-9_].*")) {
            detail.append(" (含非法字符)");
        }
        return detail.toString();
    }

    /**
     * 格式约束检查：列数据类型匹配 + 可选数据格式正则校验
     */
    private String checkFormat(String tableName, String owner, String columnName, DataStandardItemVO item) {
        String valueType = item.getValueType();
        String regexPattern = item.getRegexPattern();

        // 1. 列数据类型匹配检查（若定义了值类型）
        if (valueType != null && !valueType.trim().isEmpty()) {
            try {
                String dataType = queryColumnDataType(tableName, owner, columnName);
                if (dataType == null) {
                    return "不通过 - 表/列不存在: " + tableName + "." + columnName;
                }
                if (!isTypeMatch(dataType, valueType.toUpperCase())) {
                    return "不通过 - 列类型 " + dataType + " 不匹配标准值类型 " + valueType;
                }
            } catch (Exception e) {
                return "格式检查异常: " + e.getMessage();
            }
        }

        // 2. 数据格式正则校验（若配置了 regexPattern）
        if (regexPattern != null && !regexPattern.trim().isEmpty()) {
            return checkDataMatchesRegex(tableName, owner, columnName, regexPattern, "格式约束");
        }

        return "通过 - 格式约束检查通过"
                + (valueType == null || valueType.trim().isEmpty() ? "（未定义值类型）" : "");
    }

    /**
     * 长度约束检查：数据值长度是否在 [minValue, maxValue] 范围内
     */
    private String checkLength(String tableName, String owner, String columnName, DataStandardItemVO item) {
        Double minLen = item.getMinValue();
        Double maxLen = item.getMaxValue();
        if (minLen == null && maxLen == null) {
            return "通过 - 未定义长度范围";
        }

        try {
            SqlIdentifierValidator.validateAll(tableName, columnName);
            String sql = "SELECT " + columnName.toUpperCase()
                    + " FROM " + qualify(tableName, owner)
                    + " WHERE " + columnName.toUpperCase() + " IS NOT NULL";
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);

            List<String> violations = new ArrayList<>();
            for (Map<String, Object> row : rows) {
                Object val = row.values().iterator().next();
                if (val == null) continue;
                int len = val.toString().length();
                if ((minLen != null && len < minLen) || (maxLen != null && len > maxLen)) {
                    violations.add(val.toString());
                }
            }

            if (violations.isEmpty()) {
                return "通过 - 所有值长度在 [" + minLen + ", " + maxLen + "] 内";
            }
            return "不通过 - " + violations.size() + " 个值长度超出 [" + minLen + ", " + maxLen + "]";
        } catch (Exception e) {
            return "长度检查异常: " + e.getMessage();
        }
    }

    /**
     * 值域约束检查：优先枚举值域，否则数值范围
     */
    private String checkDomain(String tableName, String owner, String columnName, DataStandardItemVO item) {
        String enumValues = item.getEnumValues();
        Double minValue = item.getMinValue();
        Double maxValue = item.getMaxValue();

        if ((enumValues == null || enumValues.trim().isEmpty())
                && minValue == null && maxValue == null) {
            return "通过 - 未定义值域约束";
        }

        if (enumValues != null && !enumValues.trim().isEmpty()) {
            return checkEnumValues(tableName, owner, columnName, enumValues);
        }
        return checkNumericRange(tableName, owner, columnName, minValue, maxValue);
    }

    /**
     * 枚举值域检查：列中实际值是否在标准定义范围内
     */
    private String checkEnumValues(String tableName, String owner, String columnName, String enumValues) {
        try {
            SqlIdentifierValidator.validateAll(tableName, columnName);
            String sql = "SELECT DISTINCT " + columnName.toUpperCase()
                    + " FROM " + qualify(tableName, owner)
                    + " WHERE " + columnName.toUpperCase() + " IS NOT NULL";
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);

            java.util.Set<String> allowedValues = parseEnumValues(enumValues);

            List<String> violations = new ArrayList<>();
            for (Map<String, Object> row : rows) {
                Object val = row.values().iterator().next();
                if (val != null && !allowedValues.contains(val.toString().trim())) {
                    violations.add(val.toString());
                }
            }

            if (violations.isEmpty()) {
                return "通过 - 所有" + rows.size() + "个枚举值均在合法范围内";
            }
            return "不通过 - 发现 " + violations.size() + " 个非法枚举值: "
                    + String.join(",", violations.subList(0, Math.min(violations.size(), 5)));
        } catch (Exception e) {
            return "枚举检查异常: " + e.getMessage();
        }
    }

    /**
     * 数值范围检查：数值列值是否在 [minValue, maxValue] 范围
     */
    private String checkNumericRange(String tableName, String owner, String columnName, Double minValue, Double maxValue) {
        try {
            SqlIdentifierValidator.validateAll(tableName, columnName);
            String sql = "SELECT " + columnName.toUpperCase()
                    + " FROM " + qualify(tableName, owner)
                    + " WHERE " + columnName.toUpperCase() + " IS NOT NULL";
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);

            int violations = 0;
            for (Map<String, Object> row : rows) {
                Object val = row.values().iterator().next();
                if (val instanceof Number) {
                    double d = ((Number) val).doubleValue();
                    if ((minValue != null && d < minValue) || (maxValue != null && d > maxValue)) {
                        violations++;
                    }
                }
            }

            if (violations == 0) {
                return "通过 - 所有值在范围 [" + minValue + ", " + maxValue + "] 内";
            }
            return "不通过 - " + violations + " 个值超出范围 [" + minValue + ", " + maxValue + "]";
        } catch (Exception e) {
            return "范围检查异常: " + e.getMessage();
        }
    }

    /**
     * 空值约束检查：列可空性是否匹配标准定义（METADATA）
     */
    private String checkNullable(String tableName, String owner, String columnName, DataStandardItemVO item) {
        String standardValue = item.getStandardValue();
        boolean expectNotNull = standardValue == null || standardValue.trim().isEmpty()
                || standardValue.trim().equalsIgnoreCase("NOT NULL")
                || standardValue.trim().equalsIgnoreCase("N");

        try {
            SqlIdentifierValidator.validateAll(tableName, columnName);
            String sql = "SELECT NULLABLE FROM ALL_TAB_COLUMNS "
                    + "WHERE " + ownerFilter(owner)
                    + " AND TABLE_NAME = ? AND COLUMN_NAME = ? AND ROWNUM <= 1";
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    sql, tableName.toUpperCase(), columnName.toUpperCase());
            if (rows.isEmpty()) {
                return "不通过 - 表/列不存在: " + tableName + "." + columnName;
            }

            Object nb = rows.get(0).get("NULLABLE");
            boolean actuallyNullable = nb == null || "Y".equalsIgnoreCase(nb.toString());
            if (expectNotNull && actuallyNullable) {
                return "不通过 - 列 '" + columnName + "' 允许为空，但标准要求 NOT NULL";
            }
            if (!expectNotNull && !actuallyNullable) {
                return "不通过 - 列 '" + columnName + "' 不允许为空，但标准要求允许为空";
            }
            return "通过 - 空值约束一致（" + (expectNotNull ? "NOT NULL" : "NULLABLE") + "）";
        } catch (Exception e) {
            return "空值检查异常: " + e.getMessage();
        }
    }

    /**
     * 唯一性检查：列内是否存在重复值
     */
    private String checkUnique(String tableName, String owner, String columnName, DataStandardItemVO item) {
        try {
            SqlIdentifierValidator.validateAll(tableName, columnName);
            String sql = "SELECT COUNT(*) FROM ("
                    + "SELECT " + columnName.toUpperCase()
                    + " FROM " + qualify(tableName, owner)
                    + " WHERE " + columnName.toUpperCase() + " IS NOT NULL"
                    + " GROUP BY " + columnName.toUpperCase()
                    + " HAVING COUNT(*) > 1)";
            Integer dupGroups = jdbcTemplate.queryForObject(sql, Integer.class);
            if (dupGroups == null || dupGroups == 0) {
                return "通过 - 列 '" + columnName + "' 无重复值";
            }
            return "不通过 - 列 '" + columnName + "' 存在 " + dupGroups + " 组重复值";
        } catch (Exception e) {
            return "唯一性检查异常: " + e.getMessage();
        }
    }

    /**
     * 默认值检查：列默认值是否匹配标准定义（METADATA）
     */
    private String checkDefault(String tableName, String owner, String columnName, DataStandardItemVO item) {
        String standardValue = item.getStandardValue();
        if (standardValue == null || standardValue.trim().isEmpty()) {
            return "通过 - 未定义默认值";
        }

        try {
            SqlIdentifierValidator.validateAll(tableName, columnName);
            String sql = "SELECT DATA_DEFAULT FROM ALL_TAB_COLUMNS "
                    + "WHERE " + ownerFilter(owner)
                    + " AND TABLE_NAME = ? AND COLUMN_NAME = ? AND ROWNUM <= 1";
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    sql, tableName.toUpperCase(), columnName.toUpperCase());
            if (rows.isEmpty()) {
                return "不通过 - 表/列不存在: " + tableName + "." + columnName;
            }

            Object dd = rows.get(0).get("DATA_DEFAULT");
            String actual = dd == null ? "" : dd.toString().trim();
            if (actual.equalsIgnoreCase(standardValue.trim())) {
                return "通过 - 默认值一致: " + (actual.isEmpty() ? "(空)" : actual);
            }
            return "不通过 - 默认值 '" + actual + "' 与标准 '" + standardValue.trim() + "' 不一致";
        } catch (Exception e) {
            return "默认值检查异常: " + e.getMessage();
        }
    }

    /**
     * 精度约束检查：数值精度与小数位是否匹配（METADATA），标准值形如 "10,2"
     */
    private String checkPrecision(String tableName, String owner, String columnName, DataStandardItemVO item) {
        String standardValue = item.getStandardValue();
        if (standardValue == null || standardValue.trim().isEmpty()) {
            return "通过 - 未定义精度约束";
        }

        try {
            SqlIdentifierValidator.validateAll(tableName, columnName);
            String sql = "SELECT DATA_PRECISION, DATA_SCALE FROM ALL_TAB_COLUMNS "
                    + "WHERE " + ownerFilter(owner)
                    + " AND TABLE_NAME = ? AND COLUMN_NAME = ? AND ROWNUM <= 1";
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    sql, tableName.toUpperCase(), columnName.toUpperCase());
            if (rows.isEmpty()) {
                return "不通过 - 表/列不存在: " + tableName + "." + columnName;
            }

            Map<String, Object> row = rows.get(0);
            Object p = row.get("DATA_PRECISION");
            Object s = row.get("DATA_SCALE");
            String actual = (p == null ? "" : p.toString()) + "," + (s == null ? "0" : s.toString());
            String expect = standardValue.trim();
            if (actual.equals(expect)) {
                return "通过 - 精度一致: " + actual;
            }
            return "不通过 - 精度 '" + actual + "' 与标准 '" + expect + "' 不一致";
        } catch (Exception e) {
            return "精度检查异常: " + e.getMessage();
        }
    }

    /**
     * 外键/引用检查：列是否参与外键约束（METADATA）
     */
    private String checkRelation(String tableName, String owner, String columnName, DataStandardItemVO item) {
        String standardValue = item.getStandardValue();
        try {
            SqlIdentifierValidator.validateAll(tableName, columnName);
            String sql = "SELECT COUNT(*) FROM ALL_CONS_COLUMNS ACC "
                    + "JOIN ALL_CONSTRAINTS AC ON ACC.OWNER = AC.OWNER "
                    + "AND ACC.CONSTRAINT_NAME = AC.CONSTRAINT_NAME "
                    + "WHERE AC.CONSTRAINT_TYPE = 'R' "
                    + "AND " + (owner == null || owner.trim().isEmpty()
                        ? "(ACC.OWNER LIKE 'CPS%' OR ACC.OWNER IN ('LCQD', 'DATAGOV'))"
                          + " AND ACC.TABLE_NAME NOT LIKE 'DG\\_%' ESCAPE '\\'"
                          + " AND ACC.TABLE_NAME NOT LIKE 'RS\\_%' ESCAPE '\\'"
                        : "ACC.OWNER = '" + owner.trim().toUpperCase() + "'")
                    + " AND ACC.TABLE_NAME = ? AND ACC.COLUMN_NAME = ?";
            Integer fkCount = jdbcTemplate.queryForObject(
                    sql, Integer.class, tableName.toUpperCase(), columnName.toUpperCase());
            if (fkCount != null && fkCount > 0) {
                return "通过 - 列 '" + columnName + "' 已配置外键约束";
            }
            return "不通过 - 列 '" + columnName + "' 未配置外键约束"
                    + (standardValue != null && !standardValue.trim().isEmpty()
                        ? "（标准引用: " + standardValue.trim() + "）" : "");
        } catch (Exception e) {
            return "外键检查异常: " + e.getMessage();
        }
    }

    /**
     * 自定义规则检查：用 REGEX_PATTERN 校验列值
     */
    private String checkCustom(String tableName, String owner, String columnName, DataStandardItemVO item) {
        String regexPattern = item.getRegexPattern();
        if (regexPattern == null || regexPattern.trim().isEmpty()) {
            return "通过 - 未定义自定义校验正则";
        }
        return checkDataMatchesRegex(tableName, owner, columnName, regexPattern, "自定义规则");
    }

    // ========== 辅助方法 ==========

    private boolean isTypeMatch(String dataType, String valueType) {
        switch (valueType) {
            case "STRING":
                return dataType.contains("VARCHAR") || dataType.contains("CHAR")
                        || dataType.contains("TEXT") || dataType.contains("CLOB");
            case "NUMBER":
                return dataType.contains("NUMBER") || dataType.contains("INT")
                        || dataType.contains("FLOAT") || dataType.contains("DOUBLE")
                        || dataType.contains("DECIMAL");
            case "DATE":
            case "DATETIME":
                return dataType.contains("DATE") || dataType.contains("TIMESTAMP");
            case "BOOLEAN":
                return dataType.contains("NUMBER") && dataType.contains("1"); // NUMBER(1)
            default:
                return true;

        }
    }

    private java.util.Set<String> parseEnumValues(String enumValues) {
        java.util.Set<String> set = new java.util.LinkedHashSet<>();
        for (String part : enumValues.split(",")) {
            part = part.trim();
            // "0=否" → "0", "A" → "A"
            String[] kv = part.split("=");
            if (kv.length >= 1) {
                set.add(kv[0].trim());
            }
        }
        return set;
    }

    /**
     * 查询列数据类型（Oracle ALL_TAB_COLUMNS），不存在时返回 null
     */
    private String queryColumnDataType(String tableName, String owner, String columnName) {
        String sql = "SELECT DATA_TYPE FROM ALL_TAB_COLUMNS "
                + "WHERE " + ownerFilter(owner)
                + " AND TABLE_NAME = ? AND COLUMN_NAME = ? "
                + "AND ROWNUM <= 1";
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                sql, tableName.toUpperCase(), columnName.toUpperCase());
        if (rows.isEmpty()) {
            return null;
        }
        Object dt = rows.get(0).get("DATA_TYPE");
        return dt == null ? null : dt.toString().toUpperCase();
    }

    /**
     * 用正则校验列内数据值
     */
    private String checkDataMatchesRegex(String tableName, String owner, String columnName,
                                          String regexPattern, String label) {
        try {
            SqlIdentifierValidator.validateAll(tableName, columnName);
            Pattern pattern = Pattern.compile(regexPattern);
            String sql = "SELECT " + columnName.toUpperCase()
                    + " FROM " + qualify(tableName, owner)
                    + " WHERE " + columnName.toUpperCase() + " IS NOT NULL";
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);

            List<String> violations = new ArrayList<>();
            for (Map<String, Object> row : rows) {
                Object val = row.values().iterator().next();
                if (val != null && !pattern.matcher(val.toString()).matches()) {
                    violations.add(val.toString());
                }
            }

            if (violations.isEmpty()) {
                return "通过 - " + label + "：所有值匹配正则 '" + regexPattern + "'";
            }
            return "不通过 - " + label + "：" + violations.size() + " 个值不匹配正则: "
                    + String.join(",", violations.subList(0, Math.min(violations.size(), 3)));
        } catch (Exception e) {
            return label + "检查异常: " + e.getMessage();
        }
    }

    private Long toLong(Object obj) {
        if (obj == null) return null;
        if (obj instanceof Long) return (Long) obj;
        try {
            return Long.valueOf(obj.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Java 8 兼容的 Map 构造辅助（替代 Java 9+ 的 Map.of）。
     */
    private static Map<String, Object> kv(Object... keyValues) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            m.put((String) keyValues[i], keyValues[i + 1]);
        }
        return m;
    }
}
