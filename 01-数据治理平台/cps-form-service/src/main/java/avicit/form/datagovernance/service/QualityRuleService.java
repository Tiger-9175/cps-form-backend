package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.QualityRuleDao;
import avicit.form.datagovernance.dao.DataElementDao;
import avicit.form.datagovernance.dao.QualityCheckDao;
import avicit.form.datagovernance.dao.DataStandardBindingDao;
import avicit.form.datagovernance.entity.QualityRule;
import avicit.form.datagovernance.entity.DataElement;
import avicit.form.datagovernance.common.DataGovernanceConstants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.baomidou.dynamic.datasource.annotation.DS;

@Service
@DS("lcqd")
public class QualityRuleService implements IQualityRuleService {

    private static final Logger log = LoggerFactory.getLogger(QualityRuleService.class);

    @Autowired
    private QualityRuleDao qualityRuleDao;

    @Autowired
    private DataElementDao dataElementDao;

    /** 【S1】读取监控条目的 CHECK_ITEMS，用于配置一致性校验 */
    @Autowired
    private QualityCheckDao qualityCheckDao;

    /** P0-2：读取「数据元 → 表.字段」锚点，作为标准驱动规则的生成依据 */
    @Autowired
    private DataStandardBindingDao dataStandardBindingDao;

    /**
     * 【S1】检查规则配置一致性（两个差集）。
     *
     * <p>把「静默失效」显式化：规则表决定<b>能查什么类型</b>，监控条目 {@code CHECK_ITEMS} 决定
     * <b>对哪些对象查</b>。任一方向的类型缺失都会让检查悄悄不执行。</p>
     */
    public Map<String, Object> checkConfigConsistency() {
        // ---- 1) 规则表：类型集合 + 启用状态 + 名称 ----
        List<QualityRule> rules = qualityRuleDao.findAllRules();
        Set<String> allRuleTypes = new HashSet<>();
        Set<String> enabledRuleTypes = new HashSet<>();
        Map<String, String> ruleNameOf = new HashMap<>();
        if (rules != null) {
            for (QualityRule r : rules) {
                String t = r.getRuleType();
                if (t == null || t.trim().isEmpty()) {
                    continue;
                }
                t = t.trim().toUpperCase();
                allRuleTypes.add(t);
                ruleNameOf.put(t, r.getRuleName());
                String en = r.getEnabled();
                if (en != null && ("true".equalsIgnoreCase(en) || "1".equals(en))) {
                    enabledRuleTypes.add(t);
                }
            }
        }

        // ---- 2) 条目声明：CHECK_ITEMS 出现过的类型 → 声明条目数（只含 STATUS='ENABLED' 的条目）----
        Map<String, Integer> declaredCount = new LinkedHashMap<>();
        List<Map<String, Object>> itemRows = qualityCheckDao.findMonitorItemCheckItems();
        if (itemRows != null) {
            for (Map<String, Object> row : itemRows) {
                Object itemsObj = row.get("checkItems");
                if (itemsObj == null) {
                    continue;
                }
                for (String it : String.valueOf(itemsObj).split(",")) {
                    String v = it.trim().toUpperCase();
                    if (!v.isEmpty()) {
                        declaredCount.merge(v, 1, Integer::sum);
                    }
                }
            }
        }

        // ---- 3) 差集 A：条目声明了，但规则表无此类型 → 引擎取不到规则，永不执行 ----
        List<Map<String, Object>> declaredNoRule = new ArrayList<>();
        for (Map.Entry<String, Integer> e : declaredCount.entrySet()) {
            if (!allRuleTypes.contains(e.getKey())) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("ruleType", e.getKey());
                m.put("declaredItems", e.getValue());
                m.put("hint", "监控条目已声明该检查项，但检查规则表中不存在该类型，引擎会跳过 → 永不执行");
                declaredNoRule.add(m);
            }
        }

        // ---- 4) 差集 B：规则已启用，但无任何条目声明 → 按「没配就不查」也不执行 ----
        List<Map<String, Object>> enabledNoDeclared = new ArrayList<>();
        for (String t : enabledRuleTypes) {
            if (!declaredCount.containsKey(t)) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("ruleType", t);
                m.put("ruleName", ruleNameOf.get(t));
                m.put("hint", "规则已启用，但没有任何监控条目声明该检查项，按「没配就不查」不会执行");
                enabledNoDeclared.add(m);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("declaredNoRule", declaredNoRule);
        result.put("enabledNoDeclared", enabledNoDeclared);
        result.put("declaredTypeCount", declaredCount.size());
        result.put("ruleTypeCount", allRuleTypes.size());
        result.put("enabledRuleTypeCount", enabledRuleTypes.size());
        result.put("checkedItemRows", itemRows == null ? 0 : itemRows.size());
        result.put("healthy", declaredNoRule.isEmpty() && enabledNoDeclared.isEmpty());
        log.info("配置一致性校验：声明无规则 {} 项，启用无声明 {} 项",
                declaredNoRule.size(), enabledNoDeclared.size());
        return result;
    }

    @Cacheable("checkRules")
    public List<QualityRule> findAllRules() {
        return qualityRuleDao.findAllRules();
    }

    public QualityRule findByRuleName(String ruleName) {
        return qualityRuleDao.findByRuleName(ruleName);
    }

    @CacheEvict(value = "checkRules", allEntries = true)
    public void insertRule(QualityRule rule) {
        qualityRuleDao.insertRule(rule);
    }

    @CacheEvict(value = "checkRules", allEntries = true)
    public void updateRule(QualityRule rule) {
        qualityRuleDao.updateRule(rule);
    }

    @CacheEvict(value = "checkRules", allEntries = true)
    public void deleteRule(Long id) {
        qualityRuleDao.deleteRule(id);
    }

    /**
     * P2: 克隆规则（复制已有规则，只需修改差异化名称）
     * 注意：内部通过 insertRule 写入，但 Spring AOP 自调用不会触发 insertRule 上的 @CacheEvict，
     * 因此此处显式声明 @CacheEvict 以保证 checkRules 缓存被清除。
     * @param sourceId 源规则ID
     * @param newRuleName 新规则名称
     */
    @CacheEvict(value = "checkRules", allEntries = true)
    public void cloneRule(Long sourceId, String newRuleName) {
        java.util.List<QualityRule> all = qualityRuleDao.findAllRules();
        QualityRule source = null;
        for (QualityRule r : all) {
            if (r.getId().equals(sourceId)) {
                source = r;
                break;
            }
        }
        if (source == null) {
            return;
        }
        QualityRule clone = source.clone(newRuleName);
        qualityRuleDao.insertRule(clone);
    }

    /**
     * 从数据元基座自动派生质量规则（2026-08-31 P0 建设，替代前端 mock 派生）。
     *
     * <p>派生口径与演示派生器一致，三类规则：</p>
     * <ul>
     *   <li>完整性：敏感字段（sensitiveLevel 非空且非"普通"）非空校验，严重级按敏感程度 HIGH/MEDIUM</li>
     *   <li>格式：配置了 dataFormat 的数据元做格式校验（MEDIUM）</li>
     *   <li>值域：配置了 valueDomain 的数据元按参考码表校验（MEDIUM）</li>
     * </ul>
     *
     * @return 派生规则列表：ruleName/ruleCategory/ruleType/elementId/elementName/logicDesc/severity
     */
    public List<Map<String, Object>> deriveRulesFromDataElements() {
        List<Map<String, Object>> rules = new ArrayList<>();
        List<DataElement> elements;
        try {
            elements = dataElementDao.findAll();
        } catch (Exception e) {
            log.warn("[QualityRule] 数据元派生规则查询失败: {}", e.getMessage());
            return rules;
        }
        if (elements == null) return rules;

        for (DataElement de : elements) {
            if (de == null || de.getElementCode() == null) continue;
            String name = de.getChName() != null && !de.getChName().isEmpty() ? de.getChName() : de.getElementCode();
            String elementId = de.getElementCode();
            String sensitive = de.getSensitiveLevel() == null ? "" : de.getSensitiveLevel();

            // ① 完整性：敏感字段非空校验
            if (!sensitive.isEmpty() && !"普通".equals(sensitive)) {
                Map<String, Object> r = new HashMap<>();
                r.put("ruleId", "INTEGRITY-" + elementId);
                r.put("ruleName", name + "完整性校验");
                r.put("ruleCategory", "完整性");
                r.put("ruleType", "非空校验");
                r.put("elementId", elementId);
                r.put("elementName", name);
                r.put("sensitiveLevel", sensitive);
                r.put("logicDesc", "字段「" + name + "」不允许为空");
                r.put("severity", "敏感".equals(sensitive) ? "HIGH" : "MEDIUM");
                rules.add(r);
            }
            // ② 格式校验
            if (de.getDataFormat() != null && !de.getDataFormat().isEmpty()) {
                Map<String, Object> r = new HashMap<>();
                r.put("ruleId", "FORMAT-" + elementId);
                r.put("ruleName", name + "格式校验");
                r.put("ruleCategory", "格式");
                r.put("ruleType", "格式校验");
                r.put("elementId", elementId);
                r.put("elementName", name);
                r.put("logicDesc", "字段「" + name + "」应符合格式 " + de.getDataFormat());
                r.put("severity", "MEDIUM");
                rules.add(r);
            }
            // ③ 值域校验
            if (de.getValueDomain() != null && !de.getValueDomain().isEmpty()) {
                Map<String, Object> r = new HashMap<>();
                r.put("ruleId", "VALUE-" + elementId);
                r.put("ruleName", name + "值域校验");
                r.put("ruleCategory", "值域");
                r.put("ruleType", "值域校验");
                r.put("elementId", elementId);
                r.put("elementName", name);
                r.put("logicDesc", "字段「" + name + "」取值应在码表 " + de.getValueDomain() + " 内");
                r.put("severity", "MEDIUM");
                rules.add(r);
            }
        }
        return rules;
    }

    // ======================================================================
    //  P0-2 标准驱动质量规则（2026-11-09）
    //  与上面 deriveRulesFromDataElements 的区别：
    //    · 上面的方法只做「预览」（返回 Map，从不落库，也不知道要查哪张表哪个字段）
    //    · 本方法基于 M1 的「数据元 → 表.字段」锚点生成**可执行**规则，并落库
    //      （TABLE_FILTER / COLUMN_PATTERN 落具体表与字段，SOURCE_TYPE='DERIVED' 可溯源）
    // ======================================================================

    /** 长度格式：`长度 1~256` / `长度1-256` / `长度 64` */
    private static final java.util.regex.Pattern LENGTH_PATTERN =
            java.util.regex.Pattern.compile("长度\\s*(\\d+)\\s*(?:[~～\\-]\\s*(\\d+))?");

    /** 数值精度：`NUMBER(20,7)` / `NUMBER(18)` */
    private static final java.util.regex.Pattern NUMBER_PATTERN =
            java.util.regex.Pattern.compile("NUMBER\\s*\\(\\s*(\\d+)\\s*(?:,\\s*(\\d+))?\\s*\\)");

    /**
     * 按数据元锚点批量生成质量规则（可试运行）。
     *
     * @param tableName 仅处理指定表（可选，空表示全库）
     * @param dryRun    true=只预览不落库
     * @return { dryRun, generated, skipped, failed, items[] }
     */
    public Map<String, Object> generateRulesFromElements(String tableName, boolean dryRun) {
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> items = new ArrayList<>();
        int generated = 0, skipped = 0, failed = 0, monitorItemsAdded = 0;

        List<DataElement> elements;
        try {
            elements = dataElementDao.findAll();
        } catch (Exception e) {
            log.warn("[P0-2] 数据元查询失败: {}", e.getMessage());
            result.put("error", "数据元查询失败：" + e.getMessage());
            return result;
        }
        Map<Long, DataElement> elementById = new HashMap<>();
        if (elements != null) {
            for (DataElement de : elements) {
                if (de != null && de.getId() != null) {
                    elementById.put(de.getId(), de);
                }
            }
        }

        String tn = (tableName == null || tableName.trim().isEmpty()) ? null : tableName.trim();
        List<Map<String, Object>> pairs;
        try {
            pairs = dataStandardBindingDao.findElementAnchorPairs(tn);
        } catch (Exception e) {
            log.warn("[P0-2] 数据元锚点查询失败: {}", e.getMessage());
            result.put("error", "数据元锚点查询失败：" + e.getMessage());
            return result;
        }
        if (pairs == null) pairs = new ArrayList<>();

        for (Map<String, Object> pair : pairs) {
            Object eidObj = pair.get("ELEMENT_ID");
            if (eidObj == null) continue;
            Long eid = ((Number) eidObj).longValue();
            DataElement de = elementById.get(eid);
            if (de == null) continue;

            String table = strOf(pair.get("TABLE_NAME"));
            String column = strOf(pair.get("COLUMN_NAME"));
            String ts = strOf(pair.get("TABLESPACE_NAME"));
            if (table == null || column == null) continue;

            for (Map<String, Object> draft : buildDerivedRules(eid, de, table, column, ts)) {
                String ruleType = strOf(draft.get("ruleType"));
                try {
                    if (qualityRuleDao.countDerivedRule(eid, table, column, ruleType) > 0) {
                        skipped++;
                        continue;
                    }
                    if (!dryRun) {
                        QualityRule qr = new QualityRule();
                        qr.setRuleName(strOf(draft.get("ruleName")));
                        qr.setRuleType(ruleType);
                        qr.setDescription(strOf(draft.get("description")));
                        qr.setCheckLogicDesc(strOf(draft.get("checkLogicDesc")));
                        qr.setTablespaceFilter(ts);
                        qr.setTableFilter(table);
                        qr.setColumnPattern(column);
                        qr.setSeverity(strOf(draft.get("severity")));
                        qr.setEnabled("1");
                        qr.setThresholdConfig(strOf(draft.get("thresholdConfig")));
                        qr.setSourceType("DERIVED");
                        qr.setSourceRefId(eid);
                        qualityRuleDao.insertRule(qr);
                        // 同步补齐监控条目：检查引擎按 DG_QUALITY_MONITOR_ITEM.CHECK_ITEMS
                        // 决定是否执行该类型检查项，缺条目则规则「存在但不执行」
                        monitorItemsAdded += ensureMonitorItem(table, column, ts, ruleType);
                    }
                    generated++;
                    items.add(draft);
                } catch (Exception ex) {
                    failed++;
                    log.warn("[P0-2] 生成规则失败 {}.{} {}: {}", table, column, ruleType, ex.getMessage());
                }
            }
        }

        result.put("dryRun", dryRun);
        result.put("generated", generated);
        result.put("skipped", skipped);
        result.put("failed", failed);
        result.put("monitorItemsAdded", monitorItemsAdded);
        result.put("items", items);
        log.info("[P0-2] 标准驱动规则生成: dryRun={}, 生成={}, 跳过={}, 失败={}, 补监控条目={}",
                dryRun, generated, skipped, failed, monitorItemsAdded);
        return result;
    }

    /**
     * 由单个数据元的属性推导规则草稿。
     *
     * <p>★ 规则类型必须落在执行器支持的白名单内（见 QualityCheckService#dispatchRuleCheck）：</p>
     * <pre>
     *   数据元属性                    规则类型        阈值配置（JSON）
     *   DATA_FORMAT 以 ^ 开头   →   FORMAT       {"pattern":"^...$","threshold":0}
     *   DATA_FORMAT 含长度 a~b  →   FORMAT       {"pattern":"^.{a,b}$","threshold":0}
     *   VALUE_DOMAIN（码表编码）→   VALUE_RANGE  {"enum":["A","B"],"threshold":0}
     * </pre>
     * <p>为什么长度也用 FORMAT：执行器没有独立的 LENGTH 实现，
     * 而 checkFormat 会对字符类型列执行 REGEXP_LIKE，用长度正则等价实现。</p>
     * <p>码表查不到有效值时不生成值域规则——否则规则无从判断，属无效规则。</p>
     */
    private List<Map<String, Object>> buildDerivedRules(Long eid, DataElement de,
                                                        String table, String column, String ts) {
        List<Map<String, Object>> list = new ArrayList<>();
        String name = (de.getChName() != null && !de.getChName().isEmpty())
                ? de.getChName() : de.getElementCode();
        String format = de.getDataFormat() == null ? "" : de.getDataFormat().trim();
        String domain = de.getValueDomain() == null ? "" : de.getValueDomain().trim();
        String elementCode = de.getElementCode();

        // ① 正则格式 → FORMAT（checkFormat 读 thresholdConfig.pattern）
        if (format.startsWith("^")) {
            list.add(draftRule(eid, elementCode, table, column,
                    "[派生] " + name + " 格式校验（" + table + "." + column + "）",
                    DataGovernanceConstants.ISSUE_TYPE_FORMAT,
                    "由数据元 " + elementCode + " 的格式定义自动生成",
                    "字段「" + column + "」应匹配正则 " + format,
                    "{\"pattern\":" + jsonStr(format) + ",\"threshold\":0}",
                    "MEDIUM"));
        }

        // ② 长度区间 → FORMAT + 长度正则（执行器无独立 LENGTH）
        java.util.regex.Matcher m = LENGTH_PATTERN.matcher(format);
        if (m.find()) {
            String min = m.group(1);
            String max = m.group(2) != null ? m.group(2) : m.group(1);
            String lenRegex = "^.{" + min + "," + max + "}$";
            list.add(draftRule(eid, elementCode, table, column,
                    "[派生] " + name + " 长度校验（" + table + "." + column + "）",
                    DataGovernanceConstants.ISSUE_TYPE_FORMAT,
                    "由数据元 " + elementCode + " 的格式定义自动生成（长度转正则）",
                    "字段「" + column + "」长度应在 " + min + "~" + max + " 之间",
                    "{\"pattern\":" + jsonStr(lenRegex) + ",\"threshold\":0}",
                    "LOW"));
        }

        // ③ 值域 → VALUE_RANGE（checkValueRange 读 thresholdConfig.enum）
        if (!domain.isEmpty()) {
            List<String> codes = null;
            try {
                codes = dataStandardBindingDao.findReferenceCodesByDictCode(domain);
            } catch (Exception e) {
                log.warn("[P0-2] 码表 {} 取值查询失败: {}", domain, e.getMessage());
            }
            if (codes != null && !codes.isEmpty()) {
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < codes.size(); i++) {
                    if (i > 0) sb.append(',');
                    sb.append(jsonStr(codes.get(i)));
                }
                sb.append(']');
                list.add(draftRule(eid, elementCode, table, column,
                        "[派生] " + name + " 值域校验（" + table + "." + column + "）",
                        DataGovernanceConstants.ISSUE_TYPE_VALUE_RANGE,
                        "由数据元 " + elementCode + " 的码表 " + domain + " 自动展开",
                        "字段「" + column + "」取值应属于码表 " + domain + "（" + codes.size() + " 个有效值）",
                        "{\"enum\":" + sb + ",\"threshold\":0}",
                        "HIGH"));
            } else {
                log.info("[P0-2] 码表 {} 无有效码值，跳过 {}.{} 的值域规则", domain, table, column);
            }
        }

        // ④ 数值精度 → VALUE_RANGE（NUMBER(p,s)：按整数位推算非负上限）
        //    为什么按 p-s 推算：数据元写的是列类型而非业务范围，只能给出「类型可容纳的最大值」这一上界；
        //    min 取 0（金额/用量类业务上不接受负数），如业务允许负数需在数据元里显式改写格式。
        java.util.regex.Matcher num = NUMBER_PATTERN.matcher(format.toUpperCase());
        if (num.find()) {
            int precision = Integer.parseInt(num.group(1));
            int scale = num.group(2) != null ? Integer.parseInt(num.group(2)) : 0;
            int intDigits = Math.max(precision - scale, 1);
            long max = intDigits >= 18 ? Long.MAX_VALUE : (long) Math.pow(10, intDigits) - 1;
            list.add(draftRule(eid, elementCode, table, column,
                    "[派生] " + name + " 数值范围校验（" + table + "." + column + "）",
                    DataGovernanceConstants.ISSUE_TYPE_VALUE_RANGE,
                    "由数据元 " + elementCode + " 的精度定义 " + format + " 推算上限",
                    "字段「" + column + "」取值应在 0 ~ " + max + " 之间（按 NUMBER(" + precision + "," + scale + ") 推算）",
                    "{\"min\":0,\"max\":" + max + ",\"threshold\":0}",
                    "MEDIUM"));
        }

        return list;
    }

    /** 构造单条规则草稿（统一字段，避免三处重复） */
    private Map<String, Object> draftRule(Long eid, String elementCode, String table, String column,
                                          String ruleName, String ruleType, String description,
                                          String checkLogicDesc, String thresholdConfig, String severity) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("ruleName", ruleName);
        r.put("ruleType", ruleType);
        r.put("description", description);
        r.put("checkLogicDesc", checkLogicDesc);
        r.put("thresholdConfig", thresholdConfig);
        r.put("severity", severity);
        r.put("elementId", eid);
        r.put("elementCode", elementCode);
        r.put("tableName", table);
        r.put("columnName", column);
        return r;
    }

    /** 字符串转 JSON 字面量（转义反斜杠与双引号） */
    private String jsonStr(String s) {
        if (s == null) return "null";
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    /**
     * 规则覆盖率看板数据（P0-2 度量出口）。
     *
     * <p>两个指标要分开看：</p>
     * <ul>
     *   <li><b>覆盖率</b> = 已有规则的「可生成」锚点 / 可生成锚点 —— 反映规则是否跟上数据元；</li>
     *   <li><b>完备率</b> = 可生成锚点 / 全部锚点 —— 反映数据元自身定义是否完整。</li>
     * </ul>
     * <p>把两者混成一个百分比会掩盖问题：覆盖率 100% 但完备率 60%，
     * 说明规则齐了但四成数据元缺格式/值域定义，根本无从生成规则。</p>
     *
     * @return 覆盖率汇总 + 按类型/按表分布 + 缺口明细
     */
    public Map<String, Object> getRuleCoverage() {
        Map<String, Object> out = new LinkedHashMap<>();
        List<Map<String, Object>> rows;
        try {
            rows = dataStandardBindingDao.findAnchorCoverage();
        } catch (Exception e) {
            log.warn("[P0-2] 覆盖率统计失败: {}", e.getMessage());
            out.put("error", "覆盖率统计失败：" + e.getMessage());
            return out;
        }
        if (rows == null) rows = new ArrayList<>();

        int anchorTotal = rows.size();
        int generatable = 0, covered = 0, undefinable = 0;
        Map<String, int[]> byType = new LinkedHashMap<>();
        Map<String, int[]> byTable = new LinkedHashMap<>();
        List<Map<String, Object>> gaps = new ArrayList<>();

        for (Map<String, Object> row : rows) {
            String needType = strOf(row.get("NEED_TYPE"));
            int ruleCnt = intOf(row.get("RULE_CNT"));
            boolean hasRule = ruleCnt > 0;
            String table = strOf(row.get("TABLE_NAME"));
            String column = strOf(row.get("COLUMN_NAME"));

            int[] t = byTable.get(table);
            if (t == null) { t = new int[2]; byTable.put(table, t); }
            t[0]++;

            if (needType == null) {
                // 数据元既无格式也无可用码表：不是"规则没生成"，而是"无从生成"
                undefinable++;
                gaps.add(buildGap(row, "数据元缺少格式/值域定义，无法生成规则"));
                continue;
            }

            generatable++;
            if (hasRule) {
                covered++;
                t[1]++;
            } else {
                gaps.add(buildGap(row, "已有规则依据但尚未生成"));
            }

            int[] ty = byType.get(needType);
            if (ty == null) { ty = new int[2]; byType.put(needType, ty); }
            ty[0]++;
            if (hasRule) ty[1]++;
        }

        out.put("anchorTotal", anchorTotal);
        out.put("generatable", generatable);
        out.put("covered", covered);
        out.put("uncovered", generatable - covered);
        out.put("undefinable", undefinable);
        out.put("coverageRate", rate(covered, generatable));
        out.put("definitionRate", rate(generatable, anchorTotal));
        out.put("byType", toList(byType, "type"));
        out.put("byTable", toList(byTable, "table"));
        out.put("gaps", gaps);
        log.info("[P0-2] 覆盖率: 锚点={}, 可生成={}, 已覆盖={}, 无定义={}, 覆盖率={}%, 完备率={}%",
                anchorTotal, generatable, covered, undefinable,
                out.get("coverageRate"), out.get("definitionRate"));
        return out;
    }

    /** 百分比（保留一位小数），分母为 0 时返回 100（无锚点视为无需覆盖） */
    private double rate(int numerator, int denominator) {
        if (denominator <= 0) return 100.0;
        return Math.round(numerator * 1000.0 / denominator) / 10.0;
    }

    /** 缺口明细 */
    private Map<String, Object> buildGap(Map<String, Object> row, String reason) {
        Map<String, Object> g = new LinkedHashMap<>();
        g.put("tableName", strOf(row.get("TABLE_NAME")));
        g.put("columnName", strOf(row.get("COLUMN_NAME")));
        g.put("elementCode", strOf(row.get("ELEMENT_CODE")));
        g.put("elementName", strOf(row.get("ELEMENT_NAME")));
        g.put("needType", strOf(row.get("NEED_TYPE")));
        g.put("dataFormat", strOf(row.get("DATA_FORMAT")));
        g.put("valueDomain", strOf(row.get("VALUE_DOMAIN")));
        g.put("reason", reason);
        return g;
    }

    /** Map&lt;String,int[2]&gt; → [{key, total, covered, rate}] */
    private List<Map<String, Object>> toList(Map<String, int[]> src, String keyName) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Map.Entry<String, int[]> e : src.entrySet()) {
            int[] v = e.getValue();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put(keyName, e.getKey());
            m.put("total", v[0]);
            m.put("covered", v[1]);
            m.put("rate", rate(v[1], v[0]));
            list.add(m);
        }
        list.sort((a, b) -> ((Integer) b.get("total")) - ((Integer) a.get("total")));
        return list;
    }

    /** 取 int（Oracle NUMBER 可能返回 BigDecimal） */
    private int intOf(Object o) {
        if (o == null) return 0;
        if (o instanceof Number) return ((Number) o).intValue();
        try {
            return Integer.parseInt(String.valueOf(o).trim());
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * 确保该字段已声明指定检查项的监控条目（幂等）。
     *
     * <p>检查引擎的 A1 开关（{@code datagov.quality.monitor-item-driven}，默认 true）会在执行
     * 每条规则前过滤对象：只有 CHECK_ITEMS 里声明了该检查项的表/字段才会被检查。
     * 因此生成规则后必须同步补条目，否则规则「存在但永远不执行」。</p>
     *
     * @return 本次新增条目数（0 表示已声明或写入失败）
     */
    private int ensureMonitorItem(String table, String column, String ts, String checkItem) {
        try {
            if (dataStandardBindingDao.countMonitorItemByCheckItem(table, column, checkItem) > 0) {
                return 0;
            }
            String itemCode = "P0_2:" + (ts == null ? "-" : ts) + ":" + table + ":" + column + ":" + checkItem;
            return dataStandardBindingDao.insertMonitorItemForCheck(itemCode, table, column, ts, checkItem);
        } catch (Exception e) {
            log.warn("[P0-2] 补齐监控条目失败 {}.{} {}: {}", table, column, checkItem, e.getMessage());
            return 0;
        }
    }

    /** 取值转字符串，空值统一返回 null */
    private String strOf(Object o) {
        if (o == null) return null;
        String s = String.valueOf(o).trim();
        return s.isEmpty() ? null : s;
    }
}
