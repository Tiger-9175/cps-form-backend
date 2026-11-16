package avicit.form.chatbi.service;

import avicit.form.chatbi.dto.ChatTurn;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 宽表分析：把「已由指标平台 API 返回的结果表」交给大模型生成<b>结构化分析计划</b>，
 * 再由本类在内存中执行（过滤/分组/聚合/排序/取列/限行）。
 *
 * <p>大模型不返回原始行、不生成 SQL、不接触数据库；所有计算都基于会话缓存中的 columns/rows，
 * 列名必须命中现有表头，否则计划被拒绝。</p>
 */
@Service
public class ChatBiTableAnalyzer {

    private static final Logger log = LoggerFactory.getLogger(ChatBiTableAnalyzer.class);

    private static final int MAX_ROWS = 500;
    private static final int SAMPLE_ROWS = 5;
    private static final int MAX_COLUMNS = 80;
    private static final int MAX_JOIN_TABLES = 4;
    private static final int MAX_HISTORY = 3;

    private final ChatBiLlmClient llmClient;
    private final ChatBiChartAdvisor chartAdvisor;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ChatBiTableAnalyzer(ChatBiLlmClient llmClient, ChatBiChartAdvisor chartAdvisor) {
        this.llmClient = llmClient;
        this.chartAdvisor = chartAdvisor;
    }

    /** 无法处理（未启用、无表、模型返回 none、计划非法）时返回 null，由调用方回退。 */
    public TableResult analyze(String question, ChatTurn source, List<ChatTurn> history) {
        return analyze(question, source, history, Collections.singletonList(source));
    }

    public TableResult analyze(String question, ChatTurn source, List<ChatTurn> history,
                               List<ChatTurn> availableTables) {
        if (!llmClient.isAvailable() || source == null
                || source.getApiColumns() == null || source.getApiColumns().isEmpty()
                || source.getApiRows() == null || source.getApiRows().isEmpty()) {
            return null;
        }
        List<ChatTurn> tables = new ArrayList<>();
        if (availableTables != null) {
            for (ChatTurn t : availableTables) {
                if (t != null && t.getApiColumns() != null && !t.getApiColumns().isEmpty()
                        && t.getApiRows() != null && !t.getApiRows().isEmpty()) {
                    tables.add(t);
                }
            }
        }
        tables.remove(source);
        tables.add(0, source);
        if (tables.size() > MAX_JOIN_TABLES) {
            tables = new ArrayList<>(tables.subList(0, MAX_JOIN_TABLES));
        }
        List<String> columns = source.getApiColumns();
        List<List<Object>> rows = source.getApiRows();
        if (columns.size() > MAX_COLUMNS) {
            log.info("ChatBI table analyzer skipped: too many columns ({})", columns.size());
            return null;
        }

        try {
            String planText = llmClient.chat(systemPrompt(),
                    userPrompt(question, source, history, tables), "table_analyze");
            log.info("ChatBI table plan: {}", planText.length() > 2000 ? planText.substring(0, 2000) : planText);
            JsonNode plan = parseJson(planText);
            // 低置信度计划不执行，回到候选/规则链路，避免错误口径被当成结果
            if (plan.has("confidence") && plan.path("confidence").asDouble(0D) < 0.4D) {
                log.info("ChatBI table analyzer skipped: low confidence {}",
                        plan.path("confidence").asDouble());
                return null;
            }
            String operation = plan.path("operation").asText("none");
            TableResult result;
            if ("compare".equalsIgnoreCase(operation)) {
                result = executeCompare(plan, columns, rows);
            } else if ("join".equalsIgnoreCase(operation)) {
                result = executeJoin(plan, tables);
            } else if ("union".equalsIgnoreCase(operation)) {
                // UNION ALL 是默认语义；只有用户明确说“去重”才允许 distinct
                if (plan instanceof com.fasterxml.jackson.databind.node.ObjectNode
                        && !question.matches(".*(去重|distinct|唯一|不重复).*")) {
                    ((com.fasterxml.jackson.databind.node.ObjectNode) plan).put("distinct", false);
                }
                result = executeUnion(plan, tables);
            } else if ("table".equalsIgnoreCase(operation)) {
                result = execute(plan, question, columns, rows);
            } else {
                return null;
            }
            if (result != null) {
                result.setPlanJson(planText.length() > 4000 ? planText.substring(0, 4000) : planText);
                result.setConfidence(plan.has("confidence") ? plan.path("confidence").asDouble() : null);
            }
            return result;
        } catch (Exception e) {
            log.warn("ChatBI table analyzer skipped: {}", e.getMessage());
            return null;
        }
    }

    // ==================== 提示词 ====================

    private String systemPrompt() {
        return "你是企业数据分析助手。用户已经从指标平台 API 拿到一张或多张结果表。"
                + "你只能在这些表上给出结构化分析计划，禁止生成 SQL、禁止访问数据库、禁止编造列名。"
                + "只输出 JSON，不要输出解释文字。每个计划请带 confidence（0~1）。格式："
                + "{\"operation\":\"table\",\"title\":\"结果标题\",\"confidence\":0.85,"
                + "\"filters\":[{\"column\":\"列名\",\"op\":\"eq|neq|gt|gte|lt|lte|contains|in|between\",\"value\":\"值\"}],"
                + "\"groupBy\":[\"列名\"],"
                + "\"aggregates\":[{\"column\":\"列名\",\"func\":\"sum|avg|count|min|max\",\"alias\":\"输出列名\"}],"
                + "\"derive\":[{\"alias\":\"差值\",\"left\":\"列A\",\"op\":\"+|-|*|/\",\"right\":\"列B或数字\"}],"
                + "\"share\":{\"column\":\"列名\",\"by\":[\"分组列\"],\"alias\":\"占比\"},"
                + "\"contribution\":{\"column\":\"列名\",\"by\":[\"分组列\"],\"alias\":\"贡献度\"},"
                + "\"target\":{\"column\":\"实际列\",\"target\":\"目标列或数字\",\"alias\":\"目标差值\",\"pctAlias\":\"达成率\"},"
                + "\"bucket\":{\"column\":\"数值列\",\"breaks\":[90,95],\"labels\":[\"<90\",\"90-95\",\">=95\"],\"alias\":\"分档\"},"
                + "\"rank\":{\"column\":\"列名\",\"by\":[\"分组列\"],\"desc\":true,\"alias\":\"排名\"},"
                + "\"window\":{\"column\":\"任务量\",\"func\":\"cumulative|moving_avg|lag|lead\","
                + "\"by\":[\"可选分组列\"],\"orderBy\":\"时间列\",\"window\":3,\"alias\":\"累计值\"},"
                + "\"anomaly\":{\"column\":\"完成率\",\"by\":[\"可选分组列\"],\"method\":\"zscore|iqr\","
                + "\"threshold\":2.5,\"alias\":\"异常标记\"},"
                + "\"timeCompare\":{\"timeColumn\":\"月份\",\"valueColumn\":\"完成率\",\"period\":\"MoM|YoY\","
                + "\"by\":[\"可选分组列\"],\"diffAlias\":\"环比差值\",\"pctAlias\":\"环比%\"},"
                + "\"pivot\":{\"row\":\"责任人\",\"column\":\"月份\",\"value\":\"任务量\",\"aggregate\":\"sum\"},"
                + "\"stat\":{\"column\":\"完成率\",\"func\":\"median|percentile|stddev|distinct|avg|min|max\","
                + "\"p\":90,\"alias\":\"P90\"},"
                + "\"select\":[\"列名\"],"
                + "\"sort\":[{\"column\":\"列名\",\"desc\":true}],"
                + "\"limit\":20,\"note\":\"一句话说明做了什么\"}。"
                + "两值对比用：{\"operation\":\"compare\",\"title\":\"对比标题\","
                + "\"left\":{\"column\":\"维度列\",\"value\":\"A\"},\"right\":{\"column\":\"维度列\",\"value\":\"B\"},"
                + "\"measures\":[\"指标列1\",\"指标列2\"],\"note\":\"一句话说明\"}。"
                + "多表关联用：{\"operation\":\"join\",\"leftTable\":\"T1\",\"rightTable\":\"T2\","
                + "\"leftKey\":\"列名\",\"rightKey\":\"列名\",\"how\":\"left|inner\","
                + "\"groupBy\":[\"列名\"],\"aggregates\":[{\"column\":\"列名\",\"func\":\"sum|avg|count|min|max\",\"alias\":\"输出列名\"}],"
                + "\"select\":[\"T1.列A\",\"T2.列B\"],\"note\":\"一句话说明\"}。"
                + "纵向合并用：{\"operation\":\"union\",\"topTable\":\"T1\",\"bottomTable\":\"T2\","
                + "\"select\":[\"列A\",\"列B\"],\"distinct\":true,\"note\":\"一句话说明\"}。"
                + "多表时只能使用 T1/T2 别名和已列出的列，不能编造表或列；join 右表关联键必须唯一。"
                + "如果问题与这些表无关、是新的指标查询、或无法仅用这些表回答，输出 {\"operation\":\"none\"}。"
                + "规则：只能用给定列；聚合时 groupBy 可为空（全表聚合）；limit 不超过 200；"
                + "差值/占比/排名优先用 derive/share/rank，不要只返回原始行。"
                + "share/rank 的 by 省略表示“全表占比/全表排名”；只有“组内占比/组内排名”才填 by。"
                + "例：按责任人统计任务量占比 → groupBy 责任人，aggregates sum(任务量) as 任务量合计，"
                + "share.column=任务量合计，by 省略；不要填 by=责任人（否则每组恒为100%）。"
                + "时间对比用 timeCompare（环比 MoM、同比 YoY）；透视用 pivot；中位数/分位数/标准差用 stat。"
                + "pivot/stat 优先于 groupBy/aggregates；timeCompare 在分组聚合之后执行。"
                + "贡献度用 contribution（等价 share，但语义是贡献）；目标达成用 target；数值分档用 bucket。"
                + "join 后可继续 groupBy/aggregates；union 默认 UNION ALL，只有明确“去重”才设 distinct=true。";
    }

    private String userPrompt(String question, ChatTurn source, List<ChatTurn> history,
                              List<ChatTurn> tables) {
        StringBuilder sb = new StringBuilder();
        sb.append("表来源：").append(safe(source.getTitle())).append('\n');
        sb.append("列信息（列名 | 类型 | 样例值）：\n");
        List<String> columns = source.getApiColumns();
        List<List<Object>> rows = source.getApiRows();
        for (int c = 0; c < columns.size(); c++) {
            sb.append("- ").append(columns.get(c))
                    .append(" | ").append(columnType(rows, c))
                    .append(" | ").append(samples(rows, c))
                    .append('\n');
        }
        sb.append("行数：").append(rows.size()).append('\n');
        sb.append("样例行（前").append(Math.min(SAMPLE_ROWS, rows.size())).append("行）：\n");
        int limit = Math.min(SAMPLE_ROWS, rows.size());
        for (int r = 0; r < limit; r++) {
            sb.append("- ").append(joinRow(rows.get(r))).append('\n');
        }
        if (tables != null && tables.size() > 1) {
            sb.append("可用表（join/union 只能使用这些别名）：\n");
            for (int i = 0; i < tables.size(); i++) {
                ChatTurn t = tables.get(i);
                sb.append("T").append(i + 1).append(i == 0 ? "（当前源表）" : "（会话结果表）")
                        .append("；列：").append(String.join("/", t.getApiColumns())).append('\n');
                if (t.getApiRows() != null && !t.getApiRows().isEmpty()) {
                    sb.append("  样例：").append(joinRow(t.getApiRows().get(0))).append('\n');
                }
            }
            sb.append("join/union 默认 T1 为 left/top，T2 为 right/bottom；关联键必须在对应表中存在。\n");
        }
        String historyBlock = historyBlock(history);
        if (!historyBlock.isEmpty()) {
            sb.append("最近对话：\n").append(historyBlock);
        }
        sb.append("用户问题：").append(safe(question)).append('\n');
        sb.append("请输出分析计划。");
        return sb.toString();
    }

    private String historyBlock(List<ChatTurn> history) {
        if (history == null || history.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (ChatTurn t : history) {
            if (t == null || t.getQuestion() == null) {
                continue;
            }
            sb.append("- Q: ").append(safe(t.getQuestion()));
            if (t.getTitle() != null && !t.getTitle().equals(t.getQuestion())) {
                sb.append("；结果：").append(safe(t.getTitle()));
            }
            if (t.getApiColumns() != null) {
                sb.append("；列：").append(String.join("/", t.getApiColumns()));
            }
            sb.append('\n');
            if (++n >= MAX_HISTORY) {
                break;
            }
        }
        return sb.toString();
    }

    // ==================== 计划执行 ====================

    private TableResult execute(JsonNode plan, String question,
                                List<String> sourceColumns, List<List<Object>> sourceRows) throws Exception {
        Map<String, Integer> idx = new LinkedHashMap<>();
        for (int i = 0; i < sourceColumns.size(); i++) {
            idx.put(sourceColumns.get(i), i);
        }

        List<Filter> filters = parseFilters(plan.path("filters"), idx);
        List<Integer> groupIdx = parseColumns(plan.path("groupBy"), idx);
        List<Agg> aggregates = parseAggregates(plan.path("aggregates"), idx);
        List<String> select = parseNames(plan.path("select"));
        List<SortSpec> sorts = parseSorts(plan.path("sort"), idx);
        int limit = plan.path("limit").asInt(MAX_ROWS);
        if (limit <= 0) {
            limit = MAX_ROWS;
        }
        limit = Math.min(limit, MAX_ROWS);

        // 1) 过滤
        List<List<Object>> filtered = new ArrayList<>();
        for (List<Object> row : sourceRows) {
            if (row == null) {
                continue;
            }
            if (matches(row, filters)) {
                filtered.add(row);
            }
        }

        // 1.5) 透视 / 统计量：优先于普通分组
        if (plan.has("pivot") && plan.path("pivot").isObject()) {
            return executePivot(plan, filtered, sourceColumns);
        }
        if (plan.has("stat") && plan.path("stat").isObject()) {
            return executeStat(plan, filtered, sourceColumns, groupIdx);
        }

        // 2) 分组 + 聚合 / 或保留明细
        List<String> outColumns = new ArrayList<>();
        List<List<Object>> outRows;
        if (!groupIdx.isEmpty() || !aggregates.isEmpty()) {
            for (Integer gi : groupIdx) {
                outColumns.add(sourceColumns.get(gi));
            }
            List<Agg> effective = new ArrayList<>(aggregates);
            if (effective.isEmpty()) {
                Agg count = new Agg();
                count.func = "count";
                count.column = -1;
                count.alias = "行数";
                effective.add(count);
            }
            for (Agg agg : effective) {
                if (agg.alias == null || agg.alias.trim().isEmpty()) {
                    agg.alias = "count".equals(agg.func) ? "行数"
                            : agg.func + "(" + (agg.column >= 0 ? sourceColumns.get(agg.column) : "*") + ")";
                }
                outColumns.add(agg.alias);
            }
            outRows = groupAndAggregate(filtered, groupIdx, effective, outColumns.size());
        } else {
            outColumns.addAll(sourceColumns);
            outRows = new ArrayList<>(filtered);
        }

        // 2.5) 派生/占比/排名：先复制行，避免修改会话缓存里的原始结果
        if (plan.has("derive") || plan.has("target") || plan.has("bucket") || plan.has("contribution")
                || plan.has("window") || plan.has("anomaly")
                || plan.has("timeCompare") || plan.has("share") || plan.has("rank")) {
            List<List<Object>> copied = new ArrayList<>();
            for (List<Object> row : outRows) {
                copied.add(new ArrayList<>(row));
            }
            outRows = copied;
        }
        int baseCols = outColumns.size();
        applyDerive(plan.path("derive"), outRows, outColumns);
        applyTarget(plan.path("target"), outRows, outColumns);
        applyBucket(plan.path("bucket"), outRows, outColumns);
        applyContribution(plan.path("contribution"), outRows, outColumns);
        applyWindow(plan.path("window"), outRows, outColumns);
        applyAnomaly(plan.path("anomaly"), outRows, outColumns);
        applyTimeCompare(plan.path("timeCompare"), outRows, outColumns);
        applyShare(plan.path("share"), outRows, outColumns);
        applyRank(plan.path("rank"), outRows, outColumns);
        // 算子新增的列如果没出现在 select 中，自动补上，避免被“取列”裁掉
        if (!select.isEmpty()) {
            for (int i = baseCols; i < outColumns.size(); i++) {
                String added = outColumns.get(i);
                if (!select.contains(added)) {
                    select.add(added);
                }
            }
        }

        // 3) 排序（按输出列）
        Map<String, Integer> outIdx = new LinkedHashMap<>();
        for (int i = 0; i < outColumns.size(); i++) {
            outIdx.put(outColumns.get(i), i);
        }
        applySort(outRows, sorts, outIdx, sourceColumns, idx);

        // 4) 取列
        if (!select.isEmpty()) {
            List<Integer> keep = new ArrayList<>();
            List<String> keepNames = new ArrayList<>();
            Set<String> seen = new LinkedHashSet<>();
            for (String name : select) {
                Integer i = outIdx.get(name);
                if (i != null && seen.add(name)) {
                    keep.add(i);
                    keepNames.add(name);
                }
            }
            if (!keep.isEmpty()) {
                List<List<Object>> picked = new ArrayList<>();
                for (List<Object> row : outRows) {
                    List<Object> nr = new ArrayList<>();
                    for (Integer i : keep) {
                        nr.add(i < row.size() ? row.get(i) : null);
                    }
                    picked.add(nr);
                }
                outRows = picked;
                outColumns = keepNames;
            }
        }

        // 5) 限行
        if (outRows.size() > limit) {
            outRows = new ArrayList<>(outRows.subList(0, limit));
        }

        String title = textOr(plan.path("title").asText(null), question);
        String note = plan.path("note").asText("");
        String chartType = chartAdvisor.decide(outColumns, outRows);
        return new TableResult(title, outColumns, outRows, chartType, note);
    }

    // ==================== P0 算子：derive / share / rank / compare ====================

    private void applyDerive(JsonNode derives, List<List<Object>> rows, List<String> columns) {
        if (derives == null || !derives.isArray()) {
            return;
        }
        for (JsonNode d : derives) {
            String left = d.path("left").asText("");
            String right = d.path("right").asText("");
            String op = d.path("op").asText("");
            String alias = d.path("alias").asText("");
            if (left.isEmpty() || right.isEmpty() || !op.matches("[+\\-*/]")) {
                continue;
            }
            int li = indexOf(columns, left);
            int ri = indexOf(columns, right);
            Double lc = li < 0 ? parseNum(left) : null;
            Double rc = ri < 0 ? parseNum(right) : null;
            if (li < 0 && lc == null) {
                throw new IllegalArgumentException("派生列左值不存在: " + left);
            }
            if (ri < 0 && rc == null) {
                throw new IllegalArgumentException("派生列右值不存在: " + right);
            }
            if (alias == null || alias.trim().isEmpty()) {
                alias = left + op + right;
            }
            for (List<Object> row : rows) {
                Double lv = li >= 0 ? (li < row.size() ? toDouble(row.get(li)) : null) : lc;
                Double rv = ri >= 0 ? (ri < row.size() ? toDouble(row.get(ri)) : null) : rc;
                row.add(calc(lv, op, rv));
            }
            columns.add(alias);
        }
    }

    /** 贡献度：与 share 同算法，默认别名“贡献度”。 */
    private void applyContribution(JsonNode c, List<List<Object>> rows, List<String> columns) {
        if (c == null || !c.isObject()) {
            return;
        }
        String column = c.path("column").asText("");
        int ci = indexOf(columns, column);
        if (ci < 0) {
            throw new IllegalArgumentException("贡献度列不存在: " + column);
        }
        List<Integer> byIdx = new ArrayList<>();
        for (String name : parseNames(c.path("by"))) {
            int i = indexOf(columns, name);
            if (i >= 0) {
                byIdx.add(i);
            }
        }
        String alias = textOr(c.path("alias").asText(null), "贡献度");
        Map<String, Double> totals = new LinkedHashMap<>();
        for (List<Object> row : rows) {
            Double v = ci < row.size() ? toDouble(row.get(ci)) : null;
            if (v != null) {
                String key = groupKey(row, byIdx);
                totals.put(key, totals.getOrDefault(key, 0D) + v);
            }
        }
        for (List<Object> row : rows) {
            Double v = ci < row.size() ? toDouble(row.get(ci)) : null;
            Double total = totals.get(groupKey(row, byIdx));
            row.add(v == null || total == null || Math.abs(total) < 1e-12
                    ? null : round2(v / total * 100D));
        }
        columns.add(alias);
    }

    /** 目标达成：actual-target 与 actual/target*100。 */
    private void applyTarget(JsonNode t, List<List<Object>> rows, List<String> columns) {
        if (t == null || !t.isObject()) {
            return;
        }
        String col = t.path("column").asText("");
        int ci = indexOf(columns, col);
        if (ci < 0) {
            throw new IllegalArgumentException("目标列不存在: " + col);
        }
        String targetText = t.path("target").asText("");
        int ti = indexOf(columns, targetText);
        Double constant = ti < 0 ? parseNum(targetText) : null;
        String alias = textOr(t.path("alias").asText(null), "目标差值");
        String pctAlias = textOr(t.path("pctAlias").asText(null), "达成率");
        for (List<Object> row : rows) {
            Double actual = ci < row.size() ? toDouble(row.get(ci)) : null;
            Double target = ti >= 0
                    ? (ti < row.size() ? toDouble(row.get(ti)) : null) : constant;
            if (actual == null || target == null) {
                row.add(null);
                row.add(null);
                continue;
            }
            double diff = round2(actual - target);
            row.add(diff);
            row.add(Math.abs(target) < 1e-12 ? null : round2(actual / target * 100D));
        }
        columns.add(alias);
        columns.add(pctAlias);
    }

    /** 数值分档：breaks + labels。 */
    private void applyBucket(JsonNode b, List<List<Object>> rows, List<String> columns) {
        if (b == null || !b.isObject()) {
            return;
        }
        String col = b.path("column").asText("");
        int ci = indexOf(columns, col);
        if (ci < 0) {
            throw new IllegalArgumentException("分档列不存在: " + col);
        }
        List<Double> breaks = new ArrayList<>();
        for (JsonNode n : b.path("breaks")) {
            if (n.isNumber()) {
                breaks.add(n.asDouble());
            }
        }
        if (breaks.isEmpty()) {
            throw new IllegalArgumentException("bucket.breaks 不能为空");
        }
        Collections.sort(breaks);
        List<String> labels = parseNames(b.path("labels"));
        String alias = textOr(b.path("alias").asText(null), col + "分档");
        for (List<Object> row : rows) {
            Double v = ci < row.size() ? toDouble(row.get(ci)) : null;
            if (v == null) {
                row.add(null);
                continue;
            }
            int idx = 0;
            while (idx < breaks.size() && v >= breaks.get(idx)) {
                idx++;
            }
            String label = idx < labels.size() ? labels.get(idx)
                    : (idx == 0 ? "<" + fmt(breaks.get(0))
                    : (idx == breaks.size() ? ">=" + fmt(breaks.get(breaks.size() - 1))
                    : fmt(breaks.get(idx - 1)) + "-" + fmt(breaks.get(idx))));
            row.add(label);
        }
        columns.add(alias);
    }

    private void applyShare(JsonNode share, List<List<Object>> rows, List<String> columns) {
        if (share == null || !share.isObject()) {
            return;
        }
        String column = share.path("column").asText("");
        int ci = indexOf(columns, column);
        if (ci < 0) {
            throw new IllegalArgumentException("占比列不存在: " + column);
        }
        List<String> by = parseNames(share.path("by"));
        List<Integer> byIdx = new ArrayList<>();
        for (String name : by) {
            int i = indexOf(columns, name);
            if (i >= 0) {
                byIdx.add(i);
            }
        }
        String alias = textOr(share.path("alias").asText(null), "占比");

        Map<String, Double> totals = new LinkedHashMap<>();
        for (List<Object> row : rows) {
            String key = groupKey(row, byIdx);
            Double v = ci < row.size() ? toDouble(row.get(ci)) : null;
            if (v != null) {
                totals.put(key, totals.getOrDefault(key, 0D) + v);
            }
        }
        for (List<Object> row : rows) {
            String key = groupKey(row, byIdx);
            Double v = ci < row.size() ? toDouble(row.get(ci)) : null;
            Double total = totals.get(key);
            row.add(v == null || total == null || Math.abs(total) < 1e-12
                    ? null : round2(v / total * 100D));
        }
        columns.add(alias);
    }

    private void applyRank(JsonNode rank, List<List<Object>> rows, List<String> columns) {
        if (rank == null || !rank.isObject()) {
            return;
        }
        String column = rank.path("column").asText("");
        int ci = indexOf(columns, column);
        if (ci < 0) {
            throw new IllegalArgumentException("排名列不存在: " + column);
        }
        List<String> by = parseNames(rank.path("by"));
        List<Integer> byIdx = new ArrayList<>();
        for (String name : by) {
            int i = indexOf(columns, name);
            if (i >= 0) {
                byIdx.add(i);
            }
        }
        boolean desc = rank.path("desc").asBoolean(true);
        String alias = textOr(rank.path("alias").asText(null), "排名");

        for (List<Object> row : rows) {
            Double v = ci < row.size() ? toDouble(row.get(ci)) : null;
            if (v == null) {
                row.add(null);
                continue;
            }
            String key = groupKey(row, byIdx);
            Set<Double> better = new LinkedHashSet<>();
            for (List<Object> other : rows) {
                if (!key.equals(groupKey(other, byIdx))) {
                    continue;
                }
                Double ov = ci < other.size() ? toDouble(other.get(ci)) : null;
                if (ov == null) {
                    continue;
                }
                if ((desc && ov > v) || (!desc && ov < v)) {
                    better.add(ov);
                }
            }
            row.add(better.size() + 1);
        }
        columns.add(alias);
    }

    private TableResult executeCompare(JsonNode plan, List<String> columns, List<List<Object>> rows) {
        String leftCol = plan.path("left").path("column").asText("");
        String leftVal = plan.path("left").path("value").asText("");
        String rightCol = plan.path("right").path("column").asText("");
        String rightVal = plan.path("right").path("value").asText("");
        int dimIdx = indexOf(columns, leftCol);
        if (dimIdx < 0 || rightCol.isEmpty() || leftVal.isEmpty() || rightVal.isEmpty()) {
            throw new IllegalArgumentException("compare 需要合法的 left/right 维度值");
        }
        List<Object> leftRow = findDimRow(rows, dimIdx, leftVal);
        int rightDimIdx = indexOf(columns, rightCol);
        if (rightDimIdx < 0) {
            throw new IllegalArgumentException("compare 右维度列不存在: " + rightCol);
        }
        List<Object> rightRow = findDimRow(rows, rightDimIdx, rightVal);
        if (leftRow == null || rightRow == null) {
            throw new IllegalArgumentException("compare 未找到指定维度值");
        }

        List<String> measures = new ArrayList<>();
        for (JsonNode m : plan.path("measures")) {
            if (m != null && !m.asText("").trim().isEmpty()) {
                measures.add(m.asText().trim());
            }
        }
        String single = plan.path("measure").asText("");
        if (measures.isEmpty() && !single.trim().isEmpty()) {
            measures.add(single.trim());
        }
        if (measures.isEmpty()) {
            for (int c = 1; c < columns.size(); c++) {
                for (List<Object> row : rows) {
                    if (c < row.size() && toDouble(row.get(c)) != null) {
                        measures.add(columns.get(c));
                        break;
                    }
                }
                if (!measures.isEmpty()) {
                    break;
                }
            }
        }
        if (measures.isEmpty()) {
            throw new IllegalArgumentException("compare 未找到可对比的指标列");
        }

        List<String> outCols = Arrays.asList("指标", leftVal, rightVal, "差值", "差值率");
        List<List<Object>> outRows = new ArrayList<>();
        for (String measure : measures) {
            int mi = indexOf(columns, measure);
            if (mi < 0) {
                continue;
            }
            Double a = mi < leftRow.size() ? toDouble(leftRow.get(mi)) : null;
            Double b = mi < rightRow.size() ? toDouble(rightRow.get(mi)) : null;
            if (a == null || b == null) {
                continue;
            }
            double diff = round2(a - b);
            Double pct = Math.abs(b) < 1e-12 ? null : round2(diff / b * 100D);
            List<Object> or = new ArrayList<>();
            or.add(measure);
            or.add(a);
            or.add(b);
            or.add(diff);
            or.add(pct == null ? null : String.format(Locale.ROOT, "%.2f%%", pct));
            outRows.add(or);
        }
        if (outRows.isEmpty()) {
            throw new IllegalArgumentException("compare 没有可计算的数值");
        }
        String title = textOr(plan.path("title").asText(null), "指标对比");
        String note = plan.path("note").asText("");
        return new TableResult(title, outCols, outRows, "table", note);
    }

    // ==================== 多表：join / union ====================

    private TableResult executeJoin(JsonNode plan, List<ChatTurn> tables) {
        if (tables == null || tables.size() < 2) {
            throw new IllegalArgumentException("join 至少需要两张会话结果表");
        }
        int leftIdx = resolveTable(plan.path("leftTable").asText("T1"), tables, 0);
        int rightIdx = resolveTable(plan.path("rightTable").asText("T2"), tables, 1);
        if (leftIdx == rightIdx) {
            throw new IllegalArgumentException("join 左右表不能相同");
        }
        ChatTurn left = tables.get(leftIdx);
        ChatTurn right = tables.get(rightIdx);
        String leftKey = plan.path("leftKey").asText("");
        String rightKey = plan.path("rightKey").asText("");
        if (leftKey.isEmpty() || rightKey.isEmpty()) {
            String common = commonColumn(left.getApiColumns(), right.getApiColumns());
            if (common == null) {
                throw new IllegalArgumentException("join 未指定关联键，且两张表没有同名列");
            }
            leftKey = common;
            rightKey = common;
        }
        int lk = indexOf(left.getApiColumns(), leftKey);
        int rk = indexOf(right.getApiColumns(), rightKey);
        if (lk < 0 || rk < 0) {
            throw new IllegalArgumentException("join 关联键不存在: " + leftKey + "/" + rightKey);
        }
        boolean inner = "inner".equalsIgnoreCase(plan.path("how").asText("left"));

        Map<String, List<Object>> rightMap = new LinkedHashMap<>();
        for (List<Object> row : right.getApiRows()) {
            String key = str(row, rk);
            if (key.isEmpty()) {
                continue;
            }
            if (rightMap.containsKey(key)) {
                throw new IllegalArgumentException("join 右表关联键不唯一: " + key);
            }
            rightMap.put(key, row);
        }

        List<JoinSpec> specs = joinSpecs(plan.path("select"), left, right, leftIdx, rightIdx, tables, rk);
        List<String> outCols = new ArrayList<>();
        for (JoinSpec s : specs) {
            outCols.add(s.outName);
        }
        List<List<Object>> outRows = new ArrayList<>();
        for (List<Object> leftRow : left.getApiRows()) {
            String key = str(leftRow, lk);
            List<Object> rightRow = rightMap.get(key);
            if (rightRow == null && inner) {
                continue;
            }
            List<Object> out = new ArrayList<>();
            for (JoinSpec s : specs) {
                List<Object> row = s.tableIdx == leftIdx ? leftRow : rightRow;
                out.add(row == null || s.colIdx >= row.size() ? null : row.get(s.colIdx));
            }
            outRows.add(out);
            if (outRows.size() >= MAX_ROWS) {
                break;
            }
        }
        // join 后聚合：把关联结果继续 groupBy/aggregate
        JsonNode aggNode = plan.path("aggregates");
        if (aggNode.isArray() && aggNode.size() > 0) {
            Map<String, Integer> outIdx = new LinkedHashMap<>();
            for (int i = 0; i < outCols.size(); i++) {
                outIdx.put(outCols.get(i), i);
                String name = outCols.get(i);
                int dot = name.indexOf('.');
                if (dot >= 0) {
                    outIdx.put(name.substring(dot + 1), i);
                }
            }
            List<Integer> groupIdx = parseColumns(plan.path("groupBy"), outIdx);
            List<Agg> aggregates = parseAggregates(aggNode, outIdx);
            List<String> groupCols = new ArrayList<>();
            for (Integer gi : groupIdx) {
                groupCols.add(outCols.get(gi));
            }
            for (Agg agg : aggregates) {
                if (agg.alias == null || agg.alias.trim().isEmpty()) {
                    agg.alias = "count".equals(agg.func) ? "行数"
                            : agg.func + "(" + (agg.column >= 0 ? outCols.get(agg.column) : "*") + ")";
                }
                groupCols.add(agg.alias);
            }
            outRows = groupAndAggregate(outRows, groupIdx, aggregates, groupCols.size());
            outCols = groupCols;
        }
        String title = textOr(plan.path("title").asText(null), "多表关联");
        return new TableResult(title, outCols, outRows, "table", plan.path("note").asText(""));
    }

    private TableResult executeUnion(JsonNode plan, List<ChatTurn> tables) {
        if (tables == null || tables.size() < 2) {
            throw new IllegalArgumentException("union 至少需要两张会话结果表");
        }
        int topIdx = resolveTable(plan.path("topTable").asText("T1"), tables, 0);
        int bottomIdx = resolveTable(plan.path("bottomTable").asText("T2"), tables, 1);
        if (topIdx == bottomIdx) {
            throw new IllegalArgumentException("union 上下表不能相同");
        }
        ChatTurn top = tables.get(topIdx);
        ChatTurn bottom = tables.get(bottomIdx);
        List<String> names = new ArrayList<>();
        for (JsonNode n : plan.path("select")) {
            if (n != null && !n.asText("").trim().isEmpty()) {
                String text = n.asText().trim();
                int dot = text.indexOf('.');
                names.add(dot >= 0 ? text.substring(dot + 1) : text);
            }
        }
        if (names.isEmpty()) {
            names.addAll(top.getApiColumns());
        }
        List<List<Object>> outRows = new ArrayList<>();
        appendUnionRows(top, names, outRows);
        appendUnionRows(bottom, names, outRows);
        if (plan.path("distinct").asBoolean(false)) {
            Set<String> seen = new LinkedHashSet<>();
            List<List<Object>> distinctRows = new ArrayList<>();
            for (List<Object> row : outRows) {
                String key = row.toString();
                if (seen.add(key)) {
                    distinctRows.add(row);
                }
            }
            outRows = distinctRows;
        }
        String title = textOr(plan.path("title").asText(null), "结果合并");
        return new TableResult(title, names, outRows, "table", plan.path("note").asText(""));
    }

    private void appendUnionRows(ChatTurn table, List<String> names, List<List<Object>> outRows) {
        for (List<Object> row : table.getApiRows()) {
            if (outRows.size() >= MAX_ROWS) {
                return;
            }
            List<Object> out = new ArrayList<>();
            for (String name : names) {
                int idx = indexOf(table.getApiColumns(), name);
                out.add(idx >= 0 && idx < row.size() ? row.get(idx) : null);
            }
            outRows.add(out);
        }
    }

    private List<JoinSpec> joinSpecs(JsonNode select, ChatTurn left, ChatTurn right,
                                     int leftIdx, int rightIdx, List<ChatTurn> tables, int rightKeyIdx) {
        List<JoinSpec> specs = new ArrayList<>();
        if (select != null && select.isArray() && select.size() > 0) {
            for (JsonNode n : select) {
                String text = n.asText("").trim();
                if (text.isEmpty()) {
                    continue;
                }
                String prefix = null;
                String col = text;
                int dot = text.indexOf('.');
                if (dot > 0) {
                    prefix = text.substring(0, dot).trim();
                    col = text.substring(dot + 1).trim();
                }
                int tableIdx;
                int colIdx;
                if (prefix != null) {
                    tableIdx = resolveTable(prefix, tables, leftIdx);
                    colIdx = indexOf(tables.get(tableIdx).getApiColumns(), col);
                } else {
                    colIdx = indexOf(left.getApiColumns(), col);
                    tableIdx = leftIdx;
                    if (colIdx < 0) {
                        colIdx = indexOf(right.getApiColumns(), col);
                        tableIdx = rightIdx;
                    }
                }
                if (colIdx < 0) {
                    throw new IllegalArgumentException("join 取列不存在: " + text);
                }
                specs.add(new JoinSpec(tableIdx, colIdx, col));
            }
        } else {
            for (int c = 0; c < left.getApiColumns().size(); c++) {
                specs.add(new JoinSpec(leftIdx, c, left.getApiColumns().get(c)));
            }
            for (int c = 0; c < right.getApiColumns().size(); c++) {
                if (c == rightKeyIdx) {
                    continue;
                }
                specs.add(new JoinSpec(rightIdx, c, right.getApiColumns().get(c)));
            }
        }
        return specs;
    }

    private static int resolveTable(String alias, List<ChatTurn> tables, int fallback) {
        if (alias == null || alias.trim().isEmpty()) {
            return fallback;
        }
        Matcher m = Pattern.compile("(?i)T\\s*(\\d+)").matcher(alias.trim());
        if (m.find()) {
            int idx = Integer.parseInt(m.group(1)) - 1;
            if (idx >= 0 && idx < tables.size()) {
                return idx;
            }
        }
        for (int i = 0; i < tables.size(); i++) {
            String title = tables.get(i).getTitle();
            if (title != null && title.equalsIgnoreCase(alias.trim())) {
                return i;
            }
        }
        throw new IllegalArgumentException("未知表别名: " + alias);
    }

    private static String commonColumn(List<String> left, List<String> right) {
        for (String l : left) {
            for (String r : right) {
                if (l != null && l.equalsIgnoreCase(r)) {
                    return l;
                }
            }
        }
        return null;
    }

    private static class JoinSpec {
        final int tableIdx;
        final int colIdx;
        final String outName;

        JoinSpec(int tableIdx, int colIdx, String outName) {
            this.tableIdx = tableIdx;
            this.colIdx = colIdx;
            this.outName = outName;
        }
    }

    private static List<Object> findDimRow(List<List<Object>> rows, int idx, String value) {
        for (List<Object> row : rows) {
            if (row == null || idx >= row.size() || row.get(idx) == null) {
                continue;
            }
            String v = String.valueOf(row.get(idx)).trim();
            if (v.equals(value) || v.contains(value) || value.contains(v)) {
                return row;
            }
        }
        return null;
    }

    private static int indexOf(List<String> columns, String name) {
        if (name == null) {
            return -1;
        }
        for (int i = 0; i < columns.size(); i++) {
            if (name.equalsIgnoreCase(columns.get(i))) {
                return i;
            }
        }
        return -1;
    }

    private static String groupKey(List<Object> row, List<Integer> byIdx) {
        StringBuilder sb = new StringBuilder();
        for (Integer i : byIdx) {
            sb.append('\u0001').append(i < row.size() ? row.get(i) : null);
        }
        return sb.toString();
    }

    private static Double parseNum(String s) {
        try {
            return s == null ? null : Double.parseDouble(s.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static Double calc(Double left, String op, Double right) {
        if (left == null || right == null) {
            return null;
        }
        switch (op) {
            case "+": return round2(left + right);
            case "-": return round2(left - right);
            case "*": return round2(left * right);
            case "/": return Math.abs(right) < 1e-12 ? null : round2(left / right);
            default: return null;
        }
    }

    private static double round2(double v) {
        return Math.round(v * 100D) / 100D;
    }

    /** 窗口：累计、移动平均、lag/lead；可按 by 分组、按 orderBy 排序。 */
    private void applyWindow(JsonNode w, List<List<Object>> rows, List<String> columns) {
        if (w == null || !w.isObject()) {
            return;
        }
        String col = w.path("column").asText("");
        int ci = indexOf(columns, col);
        if (ci < 0) {
            throw new IllegalArgumentException("window 数值列不存在: " + col);
        }
        String func = textOr(w.path("func").asText(null), "cumulative").toLowerCase(Locale.ROOT);
        String orderBy = w.path("orderBy").asText("");
        int oi = indexOf(columns, orderBy);
        int window = Math.max(1, w.path("window").asInt(3));
        int offset = Math.max(1, w.path("offset").asInt(1));
        String alias = textOr(w.path("alias").asText(null), "window(" + col + ")");

        List<Integer> byIdx = new ArrayList<>();
        for (String name : parseNames(w.path("by"))) {
            int i = indexOf(columns, name);
            if (i >= 0) {
                byIdx.add(i);
            }
        }
        Map<String, List<Integer>> groups = new LinkedHashMap<>();
        for (int i = 0; i < rows.size(); i++) {
            groups.computeIfAbsent(groupKey(rows.get(i), byIdx), k -> new ArrayList<>()).add(i);
        }
        Map<Integer, Double> values = new LinkedHashMap<>();
        for (List<Integer> group : groups.values()) {
            group.sort(Comparator.comparing(i -> oi >= 0 ? str(rows.get(i), oi) : String.format("%08d", i)));
            double cumulative = 0D;
            Deque<Double> queue = new ArrayDeque<>();
            for (int pos = 0; pos < group.size(); pos++) {
                Integer idx = group.get(pos);
                Double v = toDouble(rows.get(idx).get(ci));
                switch (func) {
                    case "moving_avg":
                        if (v != null) {
                            queue.addLast(v);
                            if (queue.size() > window) {
                                queue.removeFirst();
                            }
                        }
                        if (queue.isEmpty()) {
                            values.put(idx, null);
                        } else {
                            double sum = 0D;
                            for (Double q : queue) {
                                sum += q;
                            }
                            values.put(idx, round2(sum / queue.size()));
                        }
                        break;
                    case "lag":
                        values.put(idx, pos >= offset ? toDouble(rows.get(group.get(pos - offset)).get(ci)) : null);
                        break;
                    case "lead":
                        values.put(idx, pos + offset < group.size()
                                ? toDouble(rows.get(group.get(pos + offset)).get(ci)) : null);
                        break;
                    default:
                        if (v != null) {
                            cumulative += v;
                        }
                        values.put(idx, round2(cumulative));
                }
            }
        }
        for (int i = 0; i < rows.size(); i++) {
            rows.get(i).add(values.get(i));
        }
        columns.add(alias);
    }

    /** 异常：zscore 或 iqr，输出 1/0 标记与原因；可按 by 分组。 */
    private void applyAnomaly(JsonNode a, List<List<Object>> rows, List<String> columns) {
        if (a != null && a.isArray() && a.size() > 0) {
            a = a.get(0);
        }
        if (a == null || !a.isObject()) {
            return;
        }
        String col = a.path("column").asText("");
        int ci = indexOf(columns, col);
        if (ci < 0) {
            throw new IllegalArgumentException("anomaly 数值列不存在: " + col);
        }
        String method = textOr(a.path("method").asText(null), "zscore").toLowerCase(Locale.ROOT);
        double threshold = a.path("threshold").asDouble(2.5D);
        String alias = textOr(a.path("alias").asText(null), "异常标记");
        String reasonAlias = alias + "说明";

        List<Integer> byIdx = new ArrayList<>();
        for (String name : parseNames(a.path("by"))) {
            int i = indexOf(columns, name);
            if (i >= 0) {
                byIdx.add(i);
            }
        }
        Map<String, List<Integer>> groups = new LinkedHashMap<>();
        for (int i = 0; i < rows.size(); i++) {
            groups.computeIfAbsent(groupKey(rows.get(i), byIdx), k -> new ArrayList<>()).add(i);
        }
        Map<Integer, Integer> flags = new LinkedHashMap<>();
        Map<Integer, String> reasons = new LinkedHashMap<>();
        for (List<Integer> group : groups.values()) {
            List<Double> values = new ArrayList<>();
            for (Integer i : group) {
                Double v = toDouble(rows.get(i).get(ci));
                if (v != null) {
                    values.add(v);
                }
            }
            if (values.size() < 3) {
                for (Integer i : group) {
                    flags.put(i, 0);
                    reasons.put(i, "");
                }
                continue;
            }
            Collections.sort(values);
            double mean = avg(values);
            double sd = values.size() > 1 ? stddev(values) : 0D;
            double q1 = percentile(values, 25);
            double q3 = percentile(values, 75);
            double iqr = q3 - q1;
            double low = q1 - 1.5D * iqr;
            double high = q3 + 1.5D * iqr;
            for (Integer i : group) {
                Double v = toDouble(rows.get(i).get(ci));
                boolean flag = false;
                String reason = "";
                if (v != null && "iqr".equals(method)) {
                    flag = iqr > 1e-12 && (v < low || v > high);
                    if (flag) {
                        reason = "值 " + fmt(v) + " 超出 IQR 区间 [" + fmt(round2(low)) + ", " + fmt(round2(high)) + "]";
                    }
                } else if (v != null && sd > 1e-12) {
                    double z = Math.abs((v - mean) / sd);
                    flag = z >= threshold;
                    if (flag) {
                        reason = "值 " + fmt(v) + " 偏离均值 " + fmt(round2(mean))
                                + "（" + String.format(Locale.ROOT, "%.1f", z) + " 个标准差）";
                    }
                }
                flags.put(i, flag ? 1 : 0);
                reasons.put(i, reason);
            }
        }
        for (int i = 0; i < rows.size(); i++) {
            rows.get(i).add(flags.getOrDefault(i, 0));
            rows.get(i).add(reasons.getOrDefault(i, ""));
        }
        columns.add(alias);
        columns.add(reasonAlias);
    }

    private static String fmt(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-9) {
            return String.valueOf((long) v);
        }
        return String.format(Locale.ROOT, "%.2f", v);
    }

    /** 环比/同比：按时间列排序后追加差值与变化率；可用 by 限定每组内比较。 */
    private void applyTimeCompare(JsonNode tc, List<List<Object>> rows, List<String> columns) {
        if (tc == null || !tc.isObject()) {
            return;
        }
        String timeCol = tc.path("timeColumn").asText("");
        String valueCol = tc.path("valueColumn").asText("");
        int ti = indexOf(columns, timeCol);
        int vi = indexOf(columns, valueCol);
        if (ti < 0 || vi < 0) {
            throw new IllegalArgumentException("timeCompare 时间列或数值列不存在");
        }
        boolean yoy = "YoY".equalsIgnoreCase(tc.path("period").asText("MoM"));
        List<String> by = parseNames(tc.path("by"));
        List<Integer> byIdx = new ArrayList<>();
        for (String name : by) {
            int i = indexOf(columns, name);
            if (i >= 0) {
                byIdx.add(i);
            }
        }
        String diffAlias = textOr(tc.path("diffAlias").asText(null), yoy ? "同比差值" : "环比差值");
        String pctAlias = textOr(tc.path("pctAlias").asText(null), yoy ? "同比%" : "环比%");

        Map<String, List<Integer>> groups = new LinkedHashMap<>();
        for (int i = 0; i < rows.size(); i++) {
            String key = groupKey(rows.get(i), byIdx);
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(i);
        }

        Map<Integer, Double> diffs = new LinkedHashMap<>();
        Map<Integer, Double> pcts = new LinkedHashMap<>();
        for (List<Integer> group : groups.values()) {
            group.sort(Comparator.comparingInt(i -> periodKey(rows.get(i), ti)));
            Map<Integer, Integer> byPeriod = new LinkedHashMap<>();
            for (Integer i : group) {
                byPeriod.put(periodKey(rows.get(i), ti), i);
            }
            for (int pos = 0; pos < group.size(); pos++) {
                Integer current = group.get(pos);
                Integer previous;
                if (yoy) {
                    int key = periodKey(rows.get(current), ti);
                    previous = key == Integer.MIN_VALUE ? null : byPeriod.get(key - 12);
                } else {
                    previous = pos > 0 ? group.get(pos - 1) : null;
                }
                Double cv = toDouble(rows.get(current).get(vi));
                Double pv = previous == null ? null : toDouble(rows.get(previous).get(vi));
                if (cv == null || pv == null) {
                    diffs.put(current, null);
                    pcts.put(current, null);
                    continue;
                }
                double diff = round2(cv - pv);
                diffs.put(current, diff);
                pcts.put(current, Math.abs(pv) < 1e-12 ? null : round2(diff / pv * 100D));
            }
        }
        for (int i = 0; i < rows.size(); i++) {
            rows.get(i).add(diffs.get(i));
            rows.get(i).add(pcts.get(i));
        }
        columns.add(diffAlias);
        columns.add(pctAlias);
    }

    private static int periodKey(List<Object> row, int col) {
        String s = str(row, col);
        Matcher m = Pattern.compile("(20\\d{2})\\D*(\\d{1,2})").matcher(s);
        if (m.find()) {
            try {
                int year = Integer.parseInt(m.group(1));
                int month = Integer.parseInt(m.group(2));
                if (month >= 1 && month <= 12) {
                    return year * 12 + month;
                }
            } catch (Exception ignored) {
                // 无法解析时按字符串排序
            }
        }
        return Integer.MIN_VALUE;
    }

    /** 透视：把“行维度 + 列维度 + 数值”长表转成宽表。 */
    private TableResult executePivot(JsonNode plan, List<List<Object>> rows, List<String> columns) {
        JsonNode p = plan.path("pivot");
        String rowCol = p.path("row").asText("");
        String colCol = p.path("column").asText("");
        String valCol = p.path("value").asText("");
        int ri = indexOf(columns, rowCol);
        int ci = indexOf(columns, colCol);
        int vi = indexOf(columns, valCol);
        if (ri < 0 || ci < 0 || vi < 0) {
            throw new IllegalArgumentException("pivot 行列或数值列不存在");
        }
        String agg = textOr(p.path("aggregate").asText(null), "sum").toLowerCase(Locale.ROOT);

        TreeSet<String> colValueSet = new TreeSet<>();
        for (List<Object> row : rows) {
            String cv = str(row, ci).trim();
            if (!cv.isEmpty()) {
                colValueSet.add(cv);
            }
        }
        List<String> colValues = new ArrayList<>(colValueSet);
        if (colValues.size() > 50) {
            colValues = new ArrayList<>(colValues.subList(0, 50));
        }

        Map<String, Map<String, double[]>> data = new TreeMap<>();
        for (List<Object> row : rows) {
            String rv = str(row, ri).trim();
            String cv = str(row, ci).trim();
            Double v = toDouble(row.get(vi));
            if (rv.isEmpty() || cv.isEmpty() || v == null) {
                continue;
            }
            double[] acc = data.computeIfAbsent(rv, k -> new LinkedHashMap<>())
                    .computeIfAbsent(cv, k -> new double[]{0D, 0D, Double.MAX_VALUE, -Double.MAX_VALUE});
            acc[0] += v;
            acc[1] += 1D;
            acc[2] = Math.min(acc[2], v);
            acc[3] = Math.max(acc[3], v);
        }

        List<String> outCols = new ArrayList<>();
        outCols.add(rowCol);
        outCols.addAll(colValues);
        List<List<Object>> outRows = new ArrayList<>();
        for (Map.Entry<String, Map<String, double[]>> e : data.entrySet()) {
            List<Object> out = new ArrayList<>();
            out.add(e.getKey());
            for (String cv : colValues) {
                double[] acc = e.getValue().get(cv);
                out.add(acc == null ? null : aggValue(acc, agg));
            }
            outRows.add(out);
            if (outRows.size() >= MAX_ROWS) {
                break;
            }
        }
        String title = textOr(plan.path("title").asText(null), "透视表");
        String note = plan.path("note").asText("");
        return new TableResult(title, outCols, outRows, "table", note);
    }

    private static Object aggValue(double[] acc, String agg) {
        long count = (long) acc[1];
        if (count <= 0) {
            return null;
        }
        switch (agg) {
            case "count": return count;
            case "avg": return round2(acc[0] / count);
            case "min": return round2(acc[2]);
            case "max": return round2(acc[3]);
            default: return round2(acc[0]);
        }
    }

    /** 统计量：中位数/分位数/标准差/去重计数；有 groupBy 时按组输出。 */
    private TableResult executeStat(JsonNode plan, List<List<Object>> rows,
                                    List<String> columns, List<Integer> groupIdx) {
        JsonNode s = plan.path("stat");
        String col = s.path("column").asText("");
        int ci = indexOf(columns, col);
        if (ci < 0) {
            throw new IllegalArgumentException("stat 统计列不存在: " + col);
        }
        String func = textOr(s.path("func").asText(null), "median").toLowerCase(Locale.ROOT);
        double p = s.path("p").asDouble(90D);
        String alias = textOr(s.path("alias").asText(null), statAlias(func, p, col));

        List<String> outCols = new ArrayList<>();
        List<List<Object>> outRows = new ArrayList<>();
        if (groupIdx.isEmpty()) {
            outCols.add(alias);
            List<Object> out = new ArrayList<>();
            out.add(statValue(rows, ci, func, p));
            outRows.add(out);
        } else {
            for (Integer gi : groupIdx) {
                outCols.add(columns.get(gi));
            }
            outCols.add(alias);
            Map<String, List<List<Object>>> groups = new LinkedHashMap<>();
            for (List<Object> row : rows) {
                groups.computeIfAbsent(groupKey(row, groupIdx), k -> new ArrayList<>()).add(row);
            }
            for (List<List<Object>> group : groups.values()) {
                if (group.isEmpty()) {
                    continue;
                }
                List<Object> out = new ArrayList<>();
                for (Integer gi : groupIdx) {
                    out.add(group.get(0).get(gi));
                }
                out.add(statValue(group, ci, func, p));
                outRows.add(out);
            }
        }
        String title = textOr(plan.path("title").asText(null), alias);
        String note = plan.path("note").asText("");
        return new TableResult(title, outCols, outRows, "table", note);
    }

    private static Object statValue(List<List<Object>> rows, int ci, String func, double p) {
        if ("distinct".equals(func)) {
            Set<String> values = new LinkedHashSet<>();
            for (List<Object> row : rows) {
                if (ci < row.size() && row.get(ci) != null) {
                    values.add(String.valueOf(row.get(ci)));
                }
            }
            return (long) values.size();
        }
        List<Double> values = new ArrayList<>();
        for (List<Object> row : rows) {
            Double v = ci < row.size() ? toDouble(row.get(ci)) : null;
            if (v != null) {
                values.add(v);
            }
        }
        if (values.isEmpty()) {
            return null;
        }
        Collections.sort(values);
        switch (func) {
            case "avg": return round2(avg(values));
            case "min": return round2(values.get(0));
            case "max": return round2(values.get(values.size() - 1));
            case "stddev": return values.size() < 2 ? 0D : round2(stddev(values));
            case "percentile": return round2(percentile(values, p));
            default: return round2(median(values));
        }
    }

    private static double avg(List<Double> values) {
        double sum = 0D;
        for (Double v : values) {
            sum += v;
        }
        return sum / values.size();
    }

    private static double median(List<Double> values) {
        int n = values.size();
        return n % 2 == 1 ? values.get(n / 2)
                : (values.get(n / 2 - 1) + values.get(n / 2)) / 2D;
    }

    private static double percentile(List<Double> values, double p) {
        double rank = Math.min(100D, Math.max(0D, p)) / 100D * (values.size() - 1);
        int low = (int) Math.floor(rank);
        int high = (int) Math.ceil(rank);
        if (low == high) {
            return values.get(low);
        }
        double weight = rank - low;
        return values.get(low) * (1D - weight) + values.get(high) * weight;
    }

    private static double stddev(List<Double> values) {
        double mean = avg(values);
        double sq = 0D;
        for (Double v : values) {
            sq += (v - mean) * (v - mean);
        }
        return Math.sqrt(sq / (values.size() - 1));
    }

    private static String statAlias(String func, double p, String col) {
        switch (func) {
            case "percentile": return "P" + (int) p + "(" + col + ")";
            case "stddev": return "标准差(" + col + ")";
            case "distinct": return "去重数(" + col + ")";
            case "avg": return "平均(" + col + ")";
            case "min": return "最小(" + col + ")";
            case "max": return "最大(" + col + ")";
            default: return "中位数(" + col + ")";
        }
    }

    private List<List<Object>> groupAndAggregate(List<List<Object>> rows, List<Integer> groupIdx,
                                                 List<Agg> aggregates, int outWidth) {
        Map<String, Object[]> groups = new LinkedHashMap<>();
        for (List<Object> row : rows) {
            StringBuilder key = new StringBuilder();
            for (Integer gi : groupIdx) {
                key.append('\u0001').append(str(row, gi));
            }
            String k = key.toString();
            Object[] acc = groups.get(k);
            if (acc == null) {
                acc = new Object[1 + aggregates.size() * 3];
                // acc[0] = long[] count; 后续每个聚合 3 个槽：sum(double)、count(long)、min/max(double[2])
                long[] counts = new long[aggregates.size()];
                acc[0] = counts;
                for (int i = 0; i < aggregates.size(); i++) {
                    acc[1 + i * 3] = 0D;          // sum
                    acc[2 + i * 3] = 0L;          // numeric count
                    acc[3 + i * 3] = new double[]{Double.NaN, Double.NaN}; // min,max
                }
                groups.put(k, acc);
            }
            long[] counts = (long[]) acc[0];
            for (int i = 0; i < aggregates.size(); i++) {
                Agg agg = aggregates.get(i);
                counts[i]++;
                Double v = agg.column >= 0 && agg.column < row.size() ? toDouble(row.get(agg.column)) : null;
                if (v != null) {
                    acc[1 + i * 3] = ((Double) acc[1 + i * 3]) + v;
                    acc[2 + i * 3] = ((Long) acc[2 + i * 3]) + 1L;
                    double[] minMax = (double[]) acc[3 + i * 3];
                    minMax[0] = Double.isNaN(minMax[0]) ? v : Math.min(minMax[0], v);
                    minMax[1] = Double.isNaN(minMax[1]) ? v : Math.max(minMax[1], v);
                }
            }
        }

        List<List<Object>> out = new ArrayList<>();
        for (Map.Entry<String, Object[]> e : groups.entrySet()) {
            Object[] acc = e.getValue();
            List<Object> row = new ArrayList<>();
            String[] parts = e.getKey().isEmpty() ? new String[0] : e.getKey().substring(1).split("\u0001", -1);
            for (String p : parts) {
                row.add(p);
            }
            long[] counts = (long[]) acc[0];
            for (int i = 0; i < aggregates.size(); i++) {
                Agg agg = aggregates.get(i);
                long cnt = (Long) acc[2 + i * 3];
                double sum = (Double) acc[1 + i * 3];
                double[] minMax = (double[]) acc[3 + i * 3];
                Object value;
                if ("count".equals(agg.func)) {
                    value = counts[i];
                } else if ("sum".equals(agg.func)) {
                    value = sum;
                } else if ("avg".equals(agg.func)) {
                    value = cnt == 0 ? null : sum / cnt;
                } else if ("min".equals(agg.func)) {
                    value = Double.isNaN(minMax[0]) ? null : minMax[0];
                } else if ("max".equals(agg.func)) {
                    value = Double.isNaN(minMax[1]) ? null : minMax[1];
                } else {
                    value = null;
                }
                row.add(value);
            }
            if (row.size() < outWidth) {
                while (row.size() < outWidth) {
                    row.add(null);
                }
            }
            out.add(row);
        }
        return out;
    }

    // ==================== 解析与工具 ====================

    private List<Filter> parseFilters(JsonNode node, Map<String, Integer> idx) {
        List<Filter> list = new ArrayList<>();
        if (node == null || !node.isArray()) {
            return list;
        }
        for (JsonNode f : node) {
            Integer col = idx.get(f.path("column").asText(""));
            if (col == null) {
                throw new IllegalArgumentException("计划引用了不存在的列: " + f.path("column").asText());
            }
            Filter filter = new Filter();
            filter.column = col;
            filter.op = f.path("op").asText("eq").toLowerCase();
            filter.value = jsonValue(f.get("value"));
            list.add(filter);
        }
        return list;
    }

    private List<Integer> parseColumns(JsonNode node, Map<String, Integer> idx) {
        List<Integer> list = new ArrayList<>();
        if (node == null || !node.isArray()) {
            return list;
        }
        for (JsonNode c : node) {
            Integer i = idx.get(c.asText(""));
            if (i != null) {
                list.add(i);
            }
        }
        return list;
    }

    private List<String> parseNames(JsonNode node) {
        List<String> list = new ArrayList<>();
        if (node == null || !node.isArray()) {
            return list;
        }
        for (JsonNode c : node) {
            String name = c.asText("");
            if (!name.trim().isEmpty()) {
                list.add(name.trim());
            }
        }
        return list;
    }

    private List<Agg> parseAggregates(JsonNode node, Map<String, Integer> idx) {
        List<Agg> list = new ArrayList<>();
        if (node == null || !node.isArray()) {
            return list;
        }
        for (JsonNode a : node) {
            String func = a.path("func").asText("").toLowerCase();
            if (!func.matches("sum|avg|count|min|max")) {
                throw new IllegalArgumentException("不支持的聚合函数: " + func);
            }
            Agg agg = new Agg();
            agg.func = func;
            String column = a.path("column").asText("");
            if ("count".equals(func) && (column.isEmpty() || "*".equals(column))) {
                agg.column = -1;
            } else {
                Integer i = idx.get(column);
                if (i == null) {
                    throw new IllegalArgumentException("计划引用了不存在的列: " + column);
                }
                agg.column = i;
            }
            agg.alias = a.path("alias").asText("");
            list.add(agg);
        }
        return list;
    }

    private List<SortSpec> parseSorts(JsonNode node, Map<String, Integer> idx) {
        List<SortSpec> list = new ArrayList<>();
        if (node == null || !node.isArray()) {
            return list;
        }
        for (JsonNode s : node) {
            String column = s.path("column").asText("");
            Integer source = idx.get(column);
            SortSpec spec = new SortSpec();
            spec.name = column;
            spec.sourceIndex = source;
            spec.desc = s.path("desc").asBoolean(false);
            list.add(spec);
        }
        return list;
    }

    private boolean matches(List<Object> row, List<Filter> filters) {
        for (Filter f : filters) {
            Object v = f.column < row.size() ? row.get(f.column) : null;
            String sv = v == null ? "" : String.valueOf(v).trim();
            String fv = f.value == null ? "" : String.valueOf(f.value).trim();
            int cmp = compare(v, f.value);
            switch (f.op) {
                case "eq":
                    if (cmp != 0) return false;
                    break;
                case "neq":
                    if (cmp == 0) return false;
                    break;
                case "gt":
                    if (cmp <= 0) return false;
                    break;
                case "gte":
                    if (cmp < 0) return false;
                    break;
                case "lt":
                    if (cmp >= 0) return false;
                    break;
                case "lte":
                    if (cmp > 0) return false;
                    break;
                case "contains":
                    if (!sv.toLowerCase().contains(fv.toLowerCase())) return false;
                    break;
                case "in":
                    if (!inValues(v, f.value)) return false;
                    break;
                case "between":
                    if (!between(v, f.value)) return false;
                    break;
                default:
                    return false;
            }
        }
        return true;
    }

    private boolean inValues(Object v, Object expected) {
        String sv = v == null ? "" : String.valueOf(v).trim();
        if (expected instanceof List) {
            for (Object o : (List<?>) expected) {
                if (sv.equalsIgnoreCase(String.valueOf(o).trim())) return true;
            }
            return false;
        }
        for (String part : String.valueOf(expected).split("[,，]")) {
            if (sv.equalsIgnoreCase(part.trim())) return true;
        }
        return false;
    }

    private boolean between(Object v, Object expected) {
        if (!(expected instanceof List) || ((List<?>) expected).size() < 2) return false;
        List<?> range = (List<?>) expected;
        return compare(v, range.get(0)) >= 0 && compare(v, range.get(1)) <= 0;
    }

    private int compare(Object a, Object b) {
        Double na = toDouble(a);
        Double nb = toDouble(b);
        if (na != null && nb != null) {
            return Double.compare(na, nb);
        }
        String sa = a == null ? "" : String.valueOf(a);
        String sb = b == null ? "" : String.valueOf(b);
        return sa.compareTo(sb);
    }

    private void applySort(List<List<Object>> rows, List<SortSpec> sorts, Map<String, Integer> outIdx,
                           List<String> sourceColumns, Map<String, Integer> sourceIdx) {
        if (sorts.isEmpty() || rows.isEmpty()) {
            return;
        }
        List<SortSpec> effective = new ArrayList<>();
        for (SortSpec s : sorts) {
            Integer out = outIdx.get(s.name);
            if (out != null) {
                s.outIndex = out;
            } else if (s.sourceIndex != null) {
                // 输出列是源列时的索引
                s.outIndex = outIdx.get(sourceColumns.get(s.sourceIndex));
            }
            if (s.outIndex != null) {
                effective.add(s);
            }
        }
        if (effective.isEmpty()) {
            return;
        }
        rows.sort((r1, r2) -> {
            for (SortSpec s : effective) {
                Object a = s.outIndex < r1.size() ? r1.get(s.outIndex) : null;
                Object b = s.outIndex < r2.size() ? r2.get(s.outIndex) : null;
                int c = compare(a, b);
                if (c != 0) {
                    return s.desc ? -c : c;
                }
            }
            return 0;
        });
    }

    private static Object jsonValue(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        if (node.isArray()) {
            List<Object> list = new ArrayList<>();
            for (JsonNode e : node) {
                list.add(jsonValue(e));
            }
            return list;
        }
        if (node.isNumber()) {
            return node.numberValue();
        }
        if (node.isBoolean()) {
            return node.booleanValue();
        }
        return node.asText();
    }

    private JsonNode parseJson(String content) throws Exception {
        String s = content == null ? "" : content.trim();
        if (s.startsWith("```")) {
            int idx = s.indexOf('\n');
            if (idx > 0) {
                s = s.substring(idx + 1);
            }
            if (s.endsWith("```")) {
                s = s.substring(0, s.length() - 3);
            }
        }
        int start = s.indexOf('{');
        int end = s.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalArgumentException("大模型未返回 JSON 计划");
        }
        return objectMapper.readTree(s.substring(start, end + 1));
    }

    private static String columnType(List<List<Object>> rows, int col) {
        int checked = 0;
        for (List<Object> row : rows) {
            if (row == null || col >= row.size() || row.get(col) == null) {
                continue;
            }
            if (toDouble(row.get(col)) == null) {
                return "文本";
            }
            if (++checked >= 20) {
                break;
            }
        }
        return "数值";
    }

    private static String samples(List<List<Object>> rows, int col) {
        Set<String> values = new LinkedHashSet<>();
        for (List<Object> row : rows) {
            if (row == null || col >= row.size() || row.get(col) == null) {
                continue;
            }
            String v = String.valueOf(row.get(col)).trim();
            if (!v.isEmpty()) {
                values.add(v.length() > 20 ? v.substring(0, 20) : v);
            }
            if (values.size() >= 3) {
                break;
            }
        }
        return String.join(", ", values);
    }

    private static String joinRow(List<Object> row) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < row.size(); i++) {
            if (i > 0) {
                sb.append(" | ");
            }
            Object v = row.get(i);
            sb.append(v == null ? "" : v);
        }
        return sb.toString();
    }

    private static String str(List<Object> row, int col) {
        if (col < 0 || col >= row.size() || row.get(col) == null) {
            return "";
        }
        return String.valueOf(row.get(col));
    }

    private static Double toDouble(Object v) {
        if (v instanceof Number) {
            return ((Number) v).doubleValue();
        }
        if (v instanceof String) {
            try {
                return Double.parseDouble(((String) v).trim().replace(",", ""));
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private static String textOr(String s, String fallback) {
        return s == null || s.trim().isEmpty() ? fallback : s;
    }

    private static class Filter {
        int column;
        String op;
        Object value;
    }

    private static class Agg {
        int column;
        String func;
        String alias;
    }

    private static class SortSpec {
        String name;
        Integer sourceIndex;
        Integer outIndex;
        boolean desc;
    }

    /** 分析结果。 */
    public static class TableResult {
        private final String title;
        private final List<String> columns;
        private final List<List<Object>> rows;
        private final String chartType;
        private final String note;
        private String planJson;
        private Double confidence;

        public TableResult(String title, List<String> columns, List<List<Object>> rows,
                           String chartType, String note) {
            this.title = title;
            this.columns = columns;
            this.rows = rows;
            this.chartType = chartType;
            this.note = note;
        }

        public String getTitle() { return title; }
        public List<String> getColumns() { return columns; }
        public List<List<Object>> getRows() { return rows; }
        public String getChartType() { return chartType; }
        public String getNote() { return note; }
        public String getPlanJson() { return planJson; }
        public void setPlanJson(String planJson) { this.planJson = planJson; }
        public Double getConfidence() { return confidence; }
        public void setConfidence(Double confidence) { this.confidence = confidence; }
    }
}
