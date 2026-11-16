package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiOperatorLexicon;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 结果二次分析器：对指标 API 已返回的二维结果做追问式分析。
 *
 * <p>零 LLM 依赖，纯规则识别（最值/均值/合计/TopN/月份筛选/维度筛选/取列）。
 * 分析优先级：取列(单行) &gt; 月份/维度筛选 &gt; 最值 &gt; TopN &gt; 均值/合计。</p>
 */
@Service
public class ChatBiResultAnalyzer {

    private static final Pattern P_MAX = Pattern.compile("最好|最高|最大|最佳|最优|最多|峰值");
    private static final Pattern P_MIN = Pattern.compile("最差|最低|最小|最少|谷值");
    private static final Pattern P_AVG = Pattern.compile("平均|均值");
    private static final Pattern P_SUM = Pattern.compile("合计|总和|总共|一共");
    private static final Pattern P_TOP = Pattern.compile("前([一二三四五六七八九十两\\d]+)|top\\s*(\\d+)");
    /** 月份：2026年9月 / 2026-09 / 9月；(?&lt;![近0-9]) 防止"近6月"被误判为筛选条件 */
    private static final Pattern P_MONTH = Pattern.compile("(?<![近0-9])(?:20\\d{2}[-年/])?(\\d{1,2})月");

    /** 算子意图统一由词库提供，避免规则、提示词、前端提示各写一套。 */
    private static final Pattern P_DIFF = ChatBiOperatorLexicon.DIFF;
    private static final Pattern P_SHARE = ChatBiOperatorLexicon.SHARE;
    private static final Pattern P_RANK = ChatBiOperatorLexicon.RANK;
    private static final Pattern P_TIME_COMPARE = ChatBiOperatorLexicon.TIME_COMPARE;
    private static final Pattern P_STAT = ChatBiOperatorLexicon.STAT;
    /** “有多少个单位/几个车间/数量”这类计数意图。 */
    private static final Pattern P_COUNT = Pattern.compile(
            "有多少|多少个|几个|几条|几项|几件|多少次|多少家|多少条|几家|数量|总数");
    private static final Pattern P_PIVOT = Pattern.compile("透视|交叉表|行转列|转置");
    private static final Pattern P_BUCKET = Pattern.compile("分档|区间统计");
    private static final Pattern P_CUMULATIVE = Pattern.compile("累计|累积|running");
    private static final Pattern P_ANOMALY = ChatBiOperatorLexicon.ANOMALY;

    public static class Analysis {
        private final List<String> columns;
        private final List<List<Object>> rows;
        private final String note;
        private final String chartType;
        /** 面向用户的一句话结论（可选）。 */
        private String summary;

        Analysis(List<String> columns, List<List<Object>> rows, String note, String chartType) {
            this.columns = columns;
            this.rows = rows;
            this.note = note;
            this.chartType = chartType;
        }

        public List<String> getColumns() { return columns; }
        public List<List<Object>> getRows() { return rows; }
        public String getNote() { return note; }
        public String getChartType() { return chartType; }
        public String getSummary() { return summary; }
        public void setSummary(String summary) { this.summary = summary; }
    }

    public Analysis analyze(String question, List<String> columns, List<List<Object>> rows, boolean allowPick) {
        if (question == null || columns == null || rows == null || rows.isEmpty() || columns.isEmpty()) {
            return null;
        }
        String q = question.trim();

        // 0. 异常识别：规则兜底，避免“标准差/异常”被模型误当成普通统计
        if (P_ANOMALY.matcher(q).find()) {
            Analysis anomaly = anomalyAnalysis(q, columns, rows);
            if (anomaly != null) {
                return anomaly;
            }
        }

        // 0. 数值分档：规则兜底
        if (P_BUCKET.matcher(q).find()) {
            Analysis bucket = bucketAnalysis(q, columns, rows);
            if (bucket != null) {
                return bucket;
            }
        }

        // 0. 累计：规则兜底，避免依赖 LLM 计划
        if (P_CUMULATIVE.matcher(q).find()) {
            Analysis cumulative = cumulativeAnalysis(q, columns, rows);
            if (cumulative != null) {
                return cumulative;
            }
        }

        // 0. 透视：规则兜底；失败则继续走原分析
        if (P_PIVOT.matcher(q).find()) {
            Analysis pivot = pivotAnalysis(q, columns, rows);
            if (pivot != null) {
                return pivot;
            }
        }

        // 0. 两值对比/差值：优先于“筛选”和“最值”，直接算出 A-B 与差值率
        if (P_DIFF.matcher(q).find()) {
            Analysis diff = compareTwoDims(q, columns, rows);
            if (diff != null) {
                return diff;
            }
        }

        // 0.1 环比/同比：在完整时间序列上计算，不能被维度筛选截断
        if (P_TIME_COMPARE.matcher(q).find()) {
            Analysis tc = timeCompareAnalysis(q, columns, rows);
            if (tc != null) {
                return tc;
            }
        }

        // 0.2 中位数/分位数/标准差/去重：全局或按问题中的维度列分组
        if (P_STAT.matcher(q).find() && !q.contains("异常") && !q.contains("离群")) {
            Analysis stat = statAnalysis(q, columns, rows);
            if (stat != null) {
                return stat;
            }
        }

        // 0.25 行数统计：例如“公司现在有多少个单位”
        if (P_COUNT.matcher(q).find()) {
            Analysis count = countAnalysis(q, columns, rows);
            if (count != null) {
                return count;
            }
        }

        // 0.3 单值属性查询：例如“主数据管理组的负责人是谁”，只返回目标字段
        Analysis lookup = attributeLookup(q, columns, rows);
        if (lookup != null) {
            return lookup;
        }

        // 1. 单行取列（最低优先级）
        if (allowPick && rows.size() == 1
                && !P_MONTH.matcher(q).find() && !P_MAX.matcher(q).find() && !P_MIN.matcher(q).find()) {
            Analysis pick = pickColumn(q, columns, rows.get(0));
            if (pick != null) {
                return pick;
            }
        }

        // 2. 月份/维度筛选
        List<List<Object>> filtered = rows;
        String filterNote = "";
        Integer month = matchMonth(q);
        if (month != null) {
            List<List<Object>> m = filterByMonth(rows, columns, month, q);
            if (m.isEmpty()) {
                return null;
            }
            filtered = m;
            filterNote = "先筛选[" + month + "月]";
        } else {
            List<List<Object>> d = filterByDim(q, rows);
            if (d != null) {
                filtered = d;
                filterNote = "先筛选[" + d.get(0).get(0) + "]";
            }
        }

        // 3. 最值 / TopN / 均值 / 合计
        boolean hasMax = P_MAX.matcher(q).find();
        boolean hasMin = P_MIN.matcher(q).find();
        Matcher top = P_TOP.matcher(q);
        int topN = top.find() ? parseTopN(top) : 0;
        boolean hasAvg = P_AVG.matcher(q).find();
        boolean hasSum = P_SUM.matcher(q).find();
        boolean hasShare = P_SHARE.matcher(q).find();
        boolean hasRank = P_RANK.matcher(q).find();
        if (q.contains("贡献") && !hasMax && !hasMin && topN <= 0 && !hasAvg && !hasSum) {
            Analysis contribution = shareAnalysis(q, columns, filtered, filterNote);
            if (contribution != null) {
                return contribution;
            }
        }
        if (hasShare && !hasMax && !hasMin && topN <= 0 && !hasAvg && !hasSum) {
            Analysis share = shareAnalysis(q, columns, filtered, filterNote);
            if (share != null) {
                return share;
            }
        }
        if (hasRank && !hasMax && !hasMin && topN <= 0 && !hasAvg && !hasSum) {
            Analysis rank = rankAnalysis(q, columns, filtered, filterNote);
            if (rank != null) {
                return rank;
            }
        }
        if (!hasMax && !hasMin && topN <= 0 && !hasAvg && !hasSum) {
            if (!filterNote.isEmpty()) {
                return new Analysis(columns, filtered, filterNote
                        + "，从指标返回的" + rows.size() + "行中筛选出" + filtered.size() + "行。", null);
            }
            return null;
        }

        if (filtered.size() < 2) {
            return null;
        }

        int vIdx = locateValueColumn(q, columns, rows);
        if (vIdx < 0) {
            return null;
        }
        String colName = columns.get(vIdx);
        String base = (filterNote.isEmpty() ? "" : filterNote + "后，")
                + "基于指标返回的" + rows.size() + "行数据按[" + colName + "]";

        if (hasMax || hasMin) {
            List<Object> best = null;
            double bestV = hasMax ? -Double.MAX_VALUE : Double.MAX_VALUE;
            for (List<Object> r : filtered) {
                Double v = toDouble(r.get(vIdx));
                if (v == null) {
                    continue;
                }
                if ((hasMax && v > bestV) || (hasMin && v < bestV)) {
                    bestV = v;
                    best = r;
                }
            }
            if (best == null) {
                return null;
            }
            List<String> outCols = new ArrayList<>();
            outCols.add(columns.get(0));
            outCols.add(colName);
            List<List<Object>> out = new ArrayList<>();
            List<Object> outRow = new ArrayList<>();
            outRow.add(best.get(0));
            outRow.add(best.get(vIdx));
            out.add(outRow);
            String aggWord = hasMax ? "最高" : "最低";
            return new Analysis(outCols, out,
                    base + "计算" + aggWord + "值"
                            + (filtered.size() < rows.size() ? "(筛选范围" + filtered.size() + "行)" : "")
                            + (countTies(filtered, vIdx, bestV) > 1
                            ? "，存在并列值，已取最先出现的一行，完整对比可查看未分析数据" : "") + "。",
                    "number");
        }

        if (topN > 0) {
            List<List<Object>> sorted = new ArrayList<>(filtered);
            final int idx = vIdx;
            sorted.sort(Comparator.comparingDouble(
                    (List<Object> r) -> {
                        Double v = toDouble(r.get(idx));
                        return v == null ? -Double.MAX_VALUE : v;
                    }
            ).reversed());
            int n = Math.min(topN, sorted.size());
            return new Analysis(columns, new ArrayList<>(sorted.subList(0, n)),
                    base + "降序排名，取前" + n + "行。", "bar");
        }

        String aggWord = hasAvg ? "平均" : "合计";
        List<Object> out = new ArrayList<>();
        for (int c = 0; c < columns.size(); c++) {
            if (c == 0) {
                out.add(aggWord + "（" + filtered.size() + "行）");
                continue;
            }
            double acc = 0;
            int cnt = 0;
            for (List<Object> r : filtered) {
                Double v = toDouble(r.get(c));
                if (v != null) {
                    acc += v;
                    cnt++;
                }
            }
            if (cnt == 0) {
                out.add(null);
            } else {
                double v = hasAvg ? acc / cnt : acc;
                out.add(Math.round(v * 100.0) / 100.0);
            }
        }
        List<List<Object>> outRows = new ArrayList<>();
        outRows.add(out);
        return new Analysis(columns, outRows, base + "计算" + aggWord + "值。", "number");
    }

    /** 占比：每行数值 / 合计，输出 维度 | 指标 | 占比。 */
    private static Analysis shareAnalysis(String q, List<String> columns,
                                          List<List<Object>> rows, String filterNote) {
        if (rows.size() < 2) {
            return null;
        }
        int vIdx = locateMeasureColumn(q, columns, rows);
        if (vIdx < 0) {
            return null;
        }
        double total = 0D;
        int count = 0;
        for (List<Object> row : rows) {
            Double v = toDouble(row.get(vIdx));
            if (v != null) {
                total += v;
                count++;
            }
        }
        if (count == 0 || Math.abs(total) < 1e-12) {
            return null;
        }
        String label = q.contains("贡献") ? "贡献度" : "占比";
        int gi = locateGroupColumn(q, columns, vIdx);
        List<String> outCols = new ArrayList<>();
        List<List<Object>> out = new ArrayList<>();
        if (gi >= 0) {
            Map<String, Double> sums = new LinkedHashMap<>();
            for (List<Object> row : rows) {
                String key = String.valueOf(row.get(gi) == null ? "" : row.get(gi));
                Double v = toDouble(row.get(vIdx));
                sums.put(key, sums.getOrDefault(key, 0D) + (v == null ? 0D : v));
            }
            outCols.add(columns.get(gi));
            outCols.add(columns.get(vIdx) + "合计");
            outCols.add(label);
            for (Map.Entry<String, Double> e : sums.entrySet()) {
                List<Object> r = new ArrayList<>();
                r.add(e.getKey());
                r.add(round2(e.getValue()));
                r.add(Math.abs(total) < 1e-12 ? null : round2(e.getValue() / total * 100D));
                out.add(r);
            }
        } else {
            outCols.add(columns.get(0));
            outCols.add(columns.get(vIdx));
            outCols.add(label);
            for (List<Object> row : rows) {
                Double v = toDouble(row.get(vIdx));
                List<Object> r = new ArrayList<>();
                r.add(row.get(0));
                r.add(v);
                r.add(v == null ? null : round2(v / total * 100D));
                out.add(r);
            }
        }
        String note = (filterNote.isEmpty() ? "" : filterNote + "后，")
                + (gi >= 0 ? "按[" + columns.get(gi) + "]汇总后，" : "")
                + "按[" + columns.get(vIdx) + "]计算" + (gi >= 0 ? "各组的" : "各行的")
                + (q.contains("贡献") ? "贡献度" : "比例") + "。";
        return new Analysis(outCols, out, note, "table");
    }

    /** 排名：按指标降序给出稠密排名，输出 维度 | 指标 | 排名。 */
    private static Analysis rankAnalysis(String q, List<String> columns,
                                         List<List<Object>> rows, String filterNote) {
        if (rows.size() < 2) {
            return null;
        }
        int vIdx = locateMeasureColumn(q, columns, rows);
        if (vIdx < 0) {
            return null;
        }
        int gi = locateGroupColumn(q, columns, vIdx);
        if (gi >= 0 && gi != vIdx) {
            Map<String, Double> sums = new LinkedHashMap<>();
            for (List<Object> row : rows) {
                String key = String.valueOf(row.get(gi) == null ? "" : row.get(gi));
                Double v = toDouble(row.get(vIdx));
                sums.put(key, sums.getOrDefault(key, 0D) + (v == null ? 0D : v));
            }
            List<Map.Entry<String, Double>> grouped = new ArrayList<>(sums.entrySet());
            grouped.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
            List<String> outCols = Arrays.asList(columns.get(gi),
                    columns.get(vIdx) + "合计", "排名");
            List<List<Object>> out = new ArrayList<>();
            for (int i = 0; i < grouped.size(); i++) {
                Map.Entry<String, Double> e = grouped.get(i);
                int rank = 1;
                for (int j = 0; j < i; j++) {
                    if (grouped.get(j).getValue() > e.getValue()) {
                        rank++;
                    }
                }
                out.add(Arrays.asList(e.getKey(), round2(e.getValue()), rank));
            }
            String note = (filterNote.isEmpty() ? "" : filterNote + "后，")
                    + "按[" + columns.get(gi) + "]汇总，再按[" + columns.get(vIdx)
                    + "]降序计算排名。";
            return new Analysis(outCols, out, note, "table");
        }
        List<List<Object>> sorted = new ArrayList<>(rows);
        sorted.sort(Comparator.comparingDouble(
                (List<Object> r) -> {
                    Double v = toDouble(r.get(vIdx));
                    return v == null ? -Double.MAX_VALUE : v;
                }
        ).reversed());
        List<String> outCols = Arrays.asList(columns.get(0), columns.get(vIdx), "排名");
        List<List<Object>> out = new ArrayList<>();
        for (List<Object> row : sorted) {
            Double v = toDouble(row.get(vIdx));
            if (v == null) {
                out.add(Arrays.asList(row.get(0), null, null));
                continue;
            }
            java.util.Set<Double> better = new java.util.LinkedHashSet<>();
            for (List<Object> other : sorted) {
                Double ov = toDouble(other.get(vIdx));
                if (ov != null && ov > v) {
                    better.add(ov);
                }
            }
            out.add(Arrays.asList(row.get(0), v, better.size() + 1));
        }
        String note = (filterNote.isEmpty() ? "" : filterNote + "后，")
                + "按[" + columns.get(vIdx) + "]降序计算排名。";
        return new Analysis(outCols, out, note, "table");
    }

    /** 环比/同比：取时间列与数值列，按时间排序后计算。 */
    private static Analysis timeCompareAnalysis(String q, List<String> columns, List<List<Object>> rows) {
        if (rows.size() < 2 || columns.size() < 2) {
            return null;
        }
        int ti = locateTimeColumn(q, columns, rows);
        if (ti < 0) {
            return null;
        }
        int vi = locateMeasureColumn(q, columns, rows);
        if (vi < 0 || vi == ti) {
            return null;
        }
        boolean yoy = q.contains("同比");
        // 同一时间可能有多行（如按开始时间统计任务量），先按时间聚合再算环比
        boolean rate = columns.get(vi).contains("率") || columns.get(vi).contains("占比")
                || columns.get(vi).contains("比例");
        Map<Integer, double[]> agg = new LinkedHashMap<>();
        Map<Integer, String> labels = new LinkedHashMap<>();
        for (List<Object> row : rows) {
            int key = periodKey(row, ti);
            double[] acc = agg.computeIfAbsent(key, k -> new double[]{0D, 0D});
            Double v = toDouble(row.get(vi));
            if (v != null) {
                acc[0] += v;
                acc[1] += 1D;
            }
            labels.putIfAbsent(key, str(row, ti));
        }
        List<Integer> keys = new ArrayList<>(agg.keySet());
        Collections.sort(keys);
        Map<Integer, Integer> byPeriod = new LinkedHashMap<>();
        for (int i = 0; i < keys.size(); i++) {
            byPeriod.put(keys.get(i), i);
        }
        List<String> outCols = Arrays.asList(columns.get(ti), columns.get(vi),
                yoy ? "同比差值" : "环比差值", yoy ? "同比%" : "环比%");
        List<List<Object>> out = new ArrayList<>();
        for (int i = 0; i < keys.size(); i++) {
            int key = keys.get(i);
            double[] acc = agg.get(key);
            Double cv = acc[1] <= 0 ? null : (rate ? acc[0] / acc[1] : acc[0]);
            Integer prevIdx = yoy ? byPeriod.get(key - 10000) : (i > 0 ? i - 1 : null);
            Double pv = null;
            if (prevIdx != null) {
                double[] prev = agg.get(keys.get(prevIdx));
                pv = prev == null || prev[1] <= 0 ? null : (rate ? prev[0] / prev[1] : prev[0]);
            }
            Double diff = cv == null || pv == null ? null : round2(cv - pv);
            Double pct = diff == null || pv == null || Math.abs(pv) < 1e-12
                    ? null : round2(diff / pv * 100D);
            out.add(Arrays.asList(labels.get(key), cv == null ? null : round2(cv), diff, pct));
        }
        String note = "按[" + columns.get(ti) + "]聚合后排序，计算[" + columns.get(vi)
                + "]的" + (yoy ? "同比" : "环比") + "差值与变化率。";
        return new Analysis(outCols, out, note, "table");
    }

    /** 统计量：全局或按问题中出现的维度列分组。 */
    private static Analysis statAnalysis(String q, List<String> columns, List<List<Object>> rows) {
        int vi = locateStatMeasureColumn(q, columns, rows);
        if (vi < 0) {
            return null;
        }
        String func = statFunc(q);
        double p = statPercentile(q);
        String alias = statAlias(func, p, columns.get(vi));
        int gi = locateGroupColumn(q, columns, vi);
        List<String> outCols = new ArrayList<>();
        List<List<Object>> out = new ArrayList<>();
        if (gi < 0) {
            outCols.add(alias);
            out.add(Collections.singletonList(statValue(rows, vi, func, p)));
        } else {
            outCols.add(columns.get(gi));
            outCols.add(alias);
            Map<String, List<List<Object>>> groups = new LinkedHashMap<>();
            for (List<Object> row : rows) {
                String key = String.valueOf(row.get(gi));
                groups.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
            }
            for (List<List<Object>> group : groups.values()) {
                out.add(Arrays.asList(group.get(0).get(gi), statValue(group, vi, func, p)));
            }
        }
        String note = (gi < 0 ? "" : "按[" + columns.get(gi) + "]分组，")
                + "计算[" + columns.get(vi) + "]的" + alias + "。";
        return new Analysis(outCols, out, note, "table");
    }

    private static int locateTimeColumn(String q, List<String> columns, List<List<Object>> rows) {
        for (int c = 0; c < columns.size(); c++) {
            if (q.contains(columns.get(c))) {
                for (List<Object> row : rows) {
                    if (c < row.size() && row.get(c) != null
                            && String.valueOf(row.get(c)).matches(".*20\\d{2}.*")) {
                        return c;
                    }
                }
            }
        }
        for (int c = 0; c < columns.size(); c++) {
            for (List<Object> row : rows) {
                if (c < row.size() && row.get(c) != null
                        && String.valueOf(row.get(c)).matches(".*20\\d{2}.*")) {
                    return c;
                }
            }
        }
        return -1;
    }

    /** 统计量列：优先取“的方差/中位数…”前面的列名，避免把“责任人”误当数值列。 */
    private static int locateStatMeasureColumn(String q, List<String> columns, List<List<Object>> rows) {
        Matcher m = P_STAT.matcher(q);
        if (m.find()) {
            String prefix = q.substring(0, m.start()).trim();
            if (prefix.endsWith("的")) {
                prefix = prefix.substring(0, prefix.length() - 1);
            }
            int best = -1;
            int bestEnd = -1;
            for (int c = 0; c < columns.size(); c++) {
                String col = columns.get(c);
                if (col == null || col.length() < 2) {
                    continue;
                }
                int pos = prefix.lastIndexOf(col);
                if (pos >= 0 && pos + col.length() > bestEnd) {
                    bestEnd = pos + col.length();
                    best = c;
                }
            }
            if (best >= 0) {
                return best;
            }
        }
        return locateMeasureColumn(q, columns, rows);
    }

    private static int locateGroupColumn(String q, List<String> columns, int valueIdx) {
        for (int c = 0; c < columns.size(); c++) {
            String col = columns.get(c);
            if (c == valueIdx || col == null || col.length() < 2) {
                continue;
            }
            if (q.contains(col)) {
                return c;
            }
        }
        return -1;
    }

    private static String statFunc(String q) {
        if (q.contains("中位数")) return "median";
        if (q.contains("分位数")) return "percentile";
        if (q.contains("标准差") || q.contains("方差")) return "stddev";
        if (q.contains("去重")) return "distinct";
        if (q.contains("平均")) return "avg";
        if (q.contains("最小")) return "min";
        if (q.contains("最大")) return "max";
        return "median";
    }

    private static double statPercentile(String q) {
        Matcher m = Pattern.compile("(\\d{1,3})\\s*分位").matcher(q);
        if (m.find()) {
            try {
                return Math.min(100, Math.max(0, Integer.parseInt(m.group(1))));
            } catch (Exception ignored) {
                // 默认 90
            }
        }
        Matcher p = Pattern.compile("[Pp](\\d{1,3})").matcher(q);
        if (p.find()) {
            try {
                return Math.min(100, Math.max(0, Integer.parseInt(p.group(1))));
            } catch (Exception ignored) {
                // 默认 90
            }
        }
        return 90D;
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
            if (v != null) values.add(v);
        }
        if (values.isEmpty()) return null;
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
        for (Double v : values) sum += v;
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
        if (low == high) return values.get(low);
        double w = rank - low;
        return values.get(low) * (1D - w) + values.get(high) * w;
    }

    private static double stddev(List<Double> values) {
        double mean = avg(values);
        double sq = 0D;
        for (Double v : values) sq += (v - mean) * (v - mean);
        return Math.sqrt(sq / (values.size() - 1));
    }

    private static int periodKey(List<Object> row, int col) {
        if (col < 0 || col >= row.size() || row.get(col) == null) return Integer.MIN_VALUE;
        Matcher m = Pattern.compile("(20\\d{2})\\D*(\\d{1,2})(?:\\D*(\\d{1,2}))?")
                .matcher(String.valueOf(row.get(col)));
        if (m.find()) {
            try {
                int month = Integer.parseInt(m.group(2));
                if (month >= 1 && month <= 12) {
                    int day = m.group(3) == null ? 0 : Integer.parseInt(m.group(3));
                    return Integer.parseInt(m.group(1)) * 10000 + month * 100 + day;
                }
            } catch (Exception ignored) {
                // 无法解析时退回字符串排序
            }
        }
        return Integer.MIN_VALUE;
    }

    /** 异常识别：按数值列计算 zscore/IQR，标记异常行并保留明细。 */
    private static Analysis anomalyAnalysis(String q, List<String> columns, List<List<Object>> rows) {
        int vi = -1;
        for (int c = 0; c < columns.size(); c++) {
            String col = columns.get(c);
            if (col != null && q.contains(col) && isNumericColumn(rows, c)) {
                vi = c;
                break;
            }
        }
        if (vi < 0) {
            vi = locateValueColumn(q, columns, rows);
        }
        if (vi < 0) {
            return null;
        }
        List<Double> values = new ArrayList<>();
        for (List<Object> row : rows) {
            Double v = vi < row.size() ? toDouble(row.get(vi)) : null;
            if (v != null) {
                values.add(v);
            }
        }
        if (values.size() < 2) {
            return null;
        }
        double mean = avg(values);
        double sd = stddev(values);
        Matcher m = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*倍").matcher(q);
        double threshold = m.find() ? Double.parseDouble(m.group(1)) : 3D;
        List<String> outCols = new ArrayList<>(columns);
        outCols.add("异常标记");
        outCols.add("异常标记说明");
        List<List<Object>> out = new ArrayList<>();
        int anomalyCount = 0;
        for (List<Object> row : rows) {
            List<Object> copy = new ArrayList<>(row);
            Double v = vi < row.size() ? toDouble(row.get(vi)) : null;
            boolean bad = v != null && sd > 1e-12
                    && Math.abs(v - mean) > threshold * sd;
            copy.add(bad ? 1 : 0);
            copy.add(bad ? "偏离均值超过" + threshold + "倍标准差" : "");
            if (bad) {
                anomalyCount++;
            }
            out.add(copy);
        }
        Analysis analysis = new Analysis(outCols, out,
                "按[" + columns.get(vi) + "]计算均值与标准差，阈值 " + threshold
                        + " 倍，标记异常行；未做筛选。", "table");
        analysis.setSummary("识别到 " + anomalyCount + " 行异常（阈值 " + threshold + " 倍标准差）。");
        return analysis;
    }

    /** 累计：按时间列聚合数值列，再计算累计值。 */
    private static Analysis cumulativeAnalysis(String q, List<String> columns, List<List<Object>> rows) {
        if (rows == null || rows.isEmpty()) {
            return null;
        }
        int ti = -1;
        for (int c = 0; c < columns.size(); c++) {
            String col = columns.get(c);
            if (col != null && (q.contains(col)
                    || (q.contains("开始") && col.contains("开始"))
                    || (q.contains("结束") && col.contains("结束")))) {
                ti = c;
                break;
            }
        }
        if (ti < 0) {
            for (int c = 0; c < columns.size(); c++) {
                if (columns.get(c) != null && isDateColumn(rows, c)) {
                    ti = c;
                    break;
                }
            }
        }
        int vi = locateMeasureColumn(q, columns, rows);
        if (ti < 0 || vi < 0 || ti == vi) {
            return null;
        }
        Map<String, Double> sums = new LinkedHashMap<>();
        for (List<Object> row : rows) {
            String key = str(row, ti);
            Double v = toDouble(row.get(vi));
            if (!key.isEmpty() && v != null) {
                sums.put(key, sums.getOrDefault(key, 0D) + v);
            }
        }
        if (sums.isEmpty()) {
            return null;
        }
        List<String> keys = new ArrayList<>(sums.keySet());
        keys.sort(String::compareTo);
        List<String> outCols = Arrays.asList(columns.get(ti),
                columns.get(vi) + "合计", "累计任务量");
        List<List<Object>> out = new ArrayList<>();
        double running = 0D;
        for (String key : keys) {
            double sum = sums.get(key);
            running += sum;
            out.add(Arrays.asList(key, round2(sum), round2(running)));
        }
        Analysis analysis = new Analysis(outCols, out,
                "按[" + columns.get(ti) + "]汇总[" + columns.get(vi)
                        + "]后计算累计值。", "table");
        analysis.setSummary("已按" + columns.get(ti) + "汇总并计算累计"
                + columns.get(vi) + "，共 " + out.size() + " 行。");
        return analysis;
    }

    private static boolean isDateColumn(List<List<Object>> rows, int c) {
        for (List<Object> row : rows) {
            if (row == null || c >= row.size() || row.get(c) == null) {
                continue;
            }
            if (String.valueOf(row.get(c)).matches(".*(20\\d{2}|\\d{1,2}月).*")) {
                return true;
            }
        }
        return false;
    }

    /** 数值分档：按列名选择固定业务分档，统计行数。 */
    private static Analysis bucketAnalysis(String q, List<String> columns, List<List<Object>> rows) {
        int vi = -1;
        for (int c = 0; c < columns.size(); c++) {
            String col = columns.get(c);
            if (col != null && col.length() >= 2 && q.contains(col) && isNumericColumn(rows, c)) {
                vi = c;
                break;
            }
        }
        if (vi < 0) {
            return null;
        }
        String col = columns.get(vi);
        double[] breaks;
        String[] labels;
        if (col.contains("工期")) {
            breaks = new double[]{7, 15, 30};
            labels = new String[]{"<=7天", "8-15天", "16-30天", ">30天"};
        } else if (col.contains("完成率") || col.contains("率")) {
            breaks = new double[]{60, 80, 90, 100};
            labels = new String[]{"<60%", "60-80%", "80-90%", "90-100%", ">=100%"};
        } else {
            breaks = new double[]{0, 10, 30};
            labels = new String[]{"<=0", "0-10", "10-30", ">30"};
        }
        long[] counts = new long[labels.length];
        for (List<Object> row : rows) {
            Double v = vi < row.size() ? toDouble(row.get(vi)) : null;
            if (v == null) {
                continue;
            }
            int idx = 0;
            while (idx < breaks.length && v > breaks[idx]) {
                idx++;
            }
            counts[idx]++;
        }
        List<List<Object>> out = new ArrayList<>();
        for (int i = 0; i < labels.length; i++) {
            List<Object> r = new ArrayList<>();
            r.add(labels[i]);
            r.add(counts[i]);
            out.add(r);
        }
        List<String> outCols = Arrays.asList(col + "分档", "任务数");
        Analysis analysis = new Analysis(outCols, out, "按[" + col + "]分档统计行数，未调用大模型。", "bar");
        analysis.setSummary("已按" + col + "分档统计，共 " + labels.length + " 档。");
        return analysis;
    }

    /** 透视规则兜底：按两个维度把数值列转成宽表。 */
    private static Analysis pivotAnalysis(String q, List<String> columns, List<List<Object>> rows) {
        if (rows.size() < 2 || columns.size() < 3) {
            return null;
        }
        int valueIdx = -1;
        for (int c = 1; c < columns.size(); c++) {
            String col = columns.get(c);
            if (col != null && q.contains(col) && isNumericColumn(rows, c)) {
                valueIdx = c;
                break;
            }
        }
        if (valueIdx < 0) {
            for (int c = 1; c < columns.size(); c++) {
                if (isNumericColumn(rows, c)) {
                    valueIdx = c;
                    break;
                }
            }
        }
        if (valueIdx < 0) {
            return null;
        }

        List<Integer> dims = new ArrayList<>();
        for (int c = 0; c < columns.size(); c++) {
            String col = columns.get(c);
            if (c == valueIdx || col == null || col.length() < 2 || isNumericColumn(rows, c)) {
                continue;
            }
            if (q.contains(col)) {
                dims.add(c);
            }
        }
        if (dims.size() < 2) {
            for (int c = 0; c < columns.size(); c++) {
                if (c != valueIdx && !isNumericColumn(rows, c) && !dims.contains(c)) {
                    dims.add(c);
                }
                if (dims.size() >= 2) {
                    break;
                }
            }
        }
        if (dims.size() < 2) {
            return null;
        }
        int rowIdx = dims.get(0);
        int colIdx = dims.get(1);
        String agg = q.contains("平均") ? "avg" : q.contains("计数") || q.contains("数量") ? "count"
                : q.contains("最大") ? "max" : q.contains("最小") ? "min" : "sum";

        Map<String, Map<String, double[]>> data = new LinkedHashMap<>();
        for (List<Object> row : rows) {
            String rv = pivotKey(str(row, rowIdx));
            String cv = pivotKey(str(row, colIdx));
            Double v = toDouble(row.get(valueIdx));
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
        if (data.isEmpty()) {
            return null;
        }
        List<String> colValues = new ArrayList<>(new LinkedHashSet<>());
        for (Map<String, double[]> m : data.values()) {
            colValues.addAll(m.keySet());
        }
        Collections.sort(colValues);
        if (colValues.size() > 50) {
            colValues = new ArrayList<>(colValues.subList(0, 50));
        }
        List<String> uniqueCols = new ArrayList<>(new LinkedHashSet<>(colValues));
        List<String> outCols = new ArrayList<>();
        outCols.add(columns.get(rowIdx));
        outCols.addAll(uniqueCols);
        List<List<Object>> outRows = new ArrayList<>();
        for (Map.Entry<String, Map<String, double[]>> e : data.entrySet()) {
            List<Object> out = new ArrayList<>();
            out.add(e.getKey());
            for (String cv : uniqueCols) {
                double[] acc = e.getValue().get(cv);
                out.add(acc == null ? null : pivotValue(acc, agg));
            }
            outRows.add(out);
        }
        String note = "按[" + columns.get(rowIdx) + "]和[" + columns.get(colIdx)
                + "]透视[" + columns.get(valueIdx) + "]；未调用大模型。";
        Analysis analysis = new Analysis(outCols, outRows, note, "table");
        analysis.setSummary("已按" + columns.get(rowIdx) + "和" + columns.get(colIdx)
                + "透视" + columns.get(valueIdx) + "，共 " + outRows.size() + " 行。");
        return analysis;
    }

    private static String str(List<Object> row, int idx) {
        if (row == null || idx < 0 || idx >= row.size() || row.get(idx) == null) {
            return "";
        }
        return String.valueOf(row.get(idx)).trim();
    }

    /** 透视列值归一：同一天的“2026-09-14 00:00:00 / 2026-09-14”合并。 */
    private static String pivotKey(String s) {
        if (s != null && s.matches("\\d{4}-\\d{2}-\\d{2}.*")) {
            return s.substring(0, 10);
        }
        return s;
    }

    private static Object pivotValue(double[] acc, String agg) {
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

    private static boolean isNumericColumn(List<List<Object>> rows, int c) {
        int numeric = 0;
        int total = 0;
        for (List<Object> row : rows) {
            if (row == null || c >= row.size() || row.get(c) == null) {
                continue;
            }
            total++;
            if (toDouble(row.get(c)) != null) {
                numeric++;
            }
            if (total >= 20) {
                break;
            }
        }
        return total > 0 && numeric * 2 >= total;
    }

    /**
     * 识别问题中出现的两个维度值（如“冲压车间”“焊装车间”），取指标列，计算 A-B。
     * 输出一行：指标 | A | B | 差值 | 差值率。
     */
    private static Analysis compareTwoDims(String q, List<String> columns, List<List<Object>> rows) {
        List<String> dims = new ArrayList<>();
        for (List<Object> r : rows) {
            if (r == null || r.isEmpty() || r.get(0) == null) {
                continue;
            }
            String dim = String.valueOf(r.get(0)).trim();
            if (dim.length() >= 2 && !dim.matches("\\d+") && q.contains(dim) && !dims.contains(dim)) {
                dims.add(dim);
            }
        }
        if (dims.size() < 2) {
            return null;
        }
        dims.sort(Comparator.comparingInt(q::indexOf));
        String leftDim = dims.get(0);
        String rightDim = dims.get(1);
        int vIdx = locateMeasureColumn(q, columns, rows);
        if (vIdx < 0) {
            return null;
        }
        List<Object> leftRow = findDimRow(rows, leftDim);
        List<Object> rightRow = findDimRow(rows, rightDim);
        if (leftRow == null || rightRow == null) {
            return null;
        }
        Double left = toDouble(leftRow.get(vIdx));
        Double right = toDouble(rightRow.get(vIdx));
        if (left == null || right == null) {
            return null;
        }
        double diff = round2(left - right);
        Double pct = right == 0 ? null : round2(diff / right * 100D);
        String colName = columns.get(vIdx);

        List<String> outCols = Arrays.asList("指标", leftDim, rightDim, "差值", "差值率");
        List<Object> outRow = new ArrayList<>();
        outRow.add(colName);
        outRow.add(left);
        outRow.add(right);
        outRow.add(diff);
        outRow.add(pct == null ? null : String.format(Locale.ROOT, "%.2f%%", pct));

        String direction = diff >= 0 ? "高" : "低";
        String note = leftDim + " " + colName + " " + fmt(left)
                + "，" + rightDim + " " + fmt(right) + "；"
                + leftDim + "比" + rightDim + direction + " " + fmt(Math.abs(diff))
                + (pct == null ? "" : "（" + String.format(Locale.ROOT, "%.2f", Math.abs(pct)) + "%）") + "。";
        return new Analysis(outCols, Collections.singletonList(outRow), note, "table");
    }

    /** 指标列：优先完整列名命中；否则按列名 2 字片段命中数取最高。 */
    private static int locateMeasureColumn(String q, List<String> columns, List<List<Object>> rows) {
        int best = -1;
        int bestScore = 0;
        for (int c = 1; c < columns.size(); c++) {
            String col = columns.get(c);
            if (col == null || col.length() < 2) {
                continue;
            }
            if (q.contains(col) && isNumericColumn(rows, c)) {
                return c;
            }
            int score = 0;
            for (int i = 0; i + 2 <= col.length(); i++) {
                String token = col.substring(i, i + 2);
                if (!token.trim().isEmpty() && q.contains(token)) {
                    score++;
                }
            }
            if (score > bestScore && isNumericColumn(rows, c)) {
                bestScore = score;
                best = c;
            }
        }
        return bestScore > 0 ? best : locateValueColumn(q, columns, rows);
    }

    private static List<Object> findDimRow(List<List<Object>> rows, String dim) {
        for (List<Object> r : rows) {
            if (r == null || r.isEmpty() || r.get(0) == null) {
                continue;
            }
            String v = String.valueOf(r.get(0)).trim();
            if (v.equals(dim) || v.contains(dim) || dim.contains(v)) {
                return r;
            }
        }
        return null;
    }

    private static double round2(double v) {
        return Math.round(v * 100D) / 100D;
    }

    private static String fmt(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-9) {
            return String.valueOf((long) v);
        }
        return String.format(Locale.ROOT, "%.2f", v);
    }

    /** 行数/去重计数：优先按问题中的实体列去重，找不到时按结果行数。 */
    private static Analysis countAnalysis(String q, List<String> columns, List<List<Object>> rows) {
        String noun = null;
        if (q.contains("单位")) noun = "单位";
        else if (q.contains("车间")) noun = "车间";
        else if (q.contains("责任人") || q.contains("负责人")) noun = "责任人";
        else if (q.contains("任务")) noun = "任务";
        else if (q.contains("部门")) noun = "部门";
        String label = noun == null ? "记录数" : noun + "数量";
        // “黄俊虎有几条任务”先按人名/工号等值过滤，再按月份过滤，最后计数
        List<List<Object>> source = filterRowsByMentionedValue(q, columns, rows);
        Integer month = matchMonth(q);
        if (month != null) {
            source = filterByMonth(source, columns, month, q);
        }
        long count = source.size();
        if (noun != null) {
            int ci = -1;
            for (int c = 0; c < columns.size(); c++) {
                String col = columns.get(c);
                if (col != null && col.contains(noun)) {
                    ci = c;
                    break;
                }
            }
            if (ci < 0 && !columns.isEmpty()) {
                ci = 0;
            }
            if (ci >= 0) {
                Set<String> distinct = new LinkedHashSet<>();
                for (List<Object> row : source) {
                    if (ci < row.size() && row.get(ci) != null) {
                        distinct.add(String.valueOf(row.get(ci)));
                    }
                }
                count = distinct.size();
            }
        }
        List<String> cols = Collections.singletonList(label);
        List<Object> out = new ArrayList<>();
        out.add(count);
        Analysis analysis = new Analysis(cols, Collections.singletonList(out),
                "先按问题中命中的维度值过滤，再统计当前结果"
                        + (noun == null ? "行数。" : "中[" + noun + "]的去重数量。"), "number");
        analysis.setSummary("当前结果共有 " + count + (noun == null ? " 条记录。" : " 个" + noun + "。"));
        return analysis;
    }

    /** 通用：如果问题里出现了结果表中的具体值（人名/工号等），先过滤这些行。 */
    private static List<List<Object>> filterRowsByMentionedValue(String q, List<String> columns,
                                                                  List<List<Object>> rows) {
        List<List<Object>> out = new ArrayList<>();
        for (List<Object> row : rows) {
            if (row == null) {
                continue;
            }
            boolean hit = false;
            for (int c = 0; c < Math.min(columns.size(), row.size()); c++) {
                String v = row.get(c) == null ? "" : String.valueOf(row.get(c)).trim();
                if (v.length() < 2 || !q.contains(v)) {
                    continue;
                }
                if (v.matches("\\d+") && !isIdColumn(columns.get(c))) {
                    continue;
                }
                hit = true;
                break;
            }
            if (hit) {
                out.add(row);
            }
        }
        return out.isEmpty() ? rows : out;
    }

    /**
     * 单值属性查询：命中“某行的某列是谁/是什么”，只返回目标列并生成一句结论。
     * 例如：主数据管理组的负责人是谁 → 负责人 | CPS_MDS。
     */
    private static Analysis attributeLookup(String q, List<String> columns, List<List<Object>> rows) {
        if (P_DIFF.matcher(q).find() || P_SHARE.matcher(q).find() || P_RANK.matcher(q).find()
                || P_TIME_COMPARE.matcher(q).find() || P_STAT.matcher(q).find()
                || P_MAX.matcher(q).find() || P_MIN.matcher(q).find()
                || P_AVG.matcher(q).find() || P_SUM.matcher(q).find() || P_TOP.matcher(q).find()) {
            return null;
        }
        // “多少”不直接排除：像“黄俊虎的工号是多少”仍需按姓名定位工号；
        // 真正的计数问题会先被 countAnalysis 处理，这里再通过目标列/维度值校验兜底。
        if (q.matches(".*(几个|数量|总数|合计|平均|最高|最低|排名|占比|环比|同比|差值|统计|分析|趋势).*")) {
            return null;
        }

        // 1. 找目标列：优先精确列名；如果“姓名工号”这种组合列与“姓名/工号”同时存在，丢掉组合列
        List<Integer> matched = new ArrayList<>();
        for (int c = 0; c < columns.size(); c++) {
            String col = columns.get(c);
            if (col != null && col.length() >= 2 && q.contains(col)) {
                matched.add(c);
            }
        }
        List<Integer> targets = new ArrayList<>();
        for (Integer c : matched) {
            if (!shadowedColumn(c, matched, columns)) {
                targets.add(c);
            }
        }

        // 2. 从任意列中收集用户点名的值（支持“张三和李四”“工号1001、1002”）
        Map<Integer, List<String>> matches = new LinkedHashMap<>();
        for (List<Object> row : rows) {
            if (row == null) {
                continue;
            }
            for (int c = 0; c < Math.min(columns.size(), row.size()); c++) {
                String v = row.get(c) == null ? "" : String.valueOf(row.get(c)).trim();
                if (v.length() < 2 || !q.contains(v)) {
                    continue;
                }
                // 纯数字只允许工号/编号类列，避免序号 1、2 误命中
                if (v.matches("\\d+") && !isIdColumn(columns.get(c))) {
                    continue;
                }
                List<String> vals = matches.computeIfAbsent(c, k -> new ArrayList<>());
                if (!vals.contains(v)) {
                    vals.add(v);
                }
            }
        }
        if (matches.isEmpty()) {
            return null;
        }

        // 选最像“维度”的列：命中值越多越优先；普通维度优先于目标列，ID 目标列次之
        int dimCol = -1;
        int bestScore = -1;
        for (Map.Entry<Integer, List<String>> e : matches.entrySet()) {
            int c = e.getKey();
            int score = e.getValue().size() * 10;
            if (!targets.contains(c)) {
                score += 5;
            } else if (isIdColumn(columns.get(c))) {
                score += 2;
            }
            if (score > bestScore) {
                bestScore = score;
                dimCol = c;
            }
        }
        List<String> dimVals = matches.get(dimCol);
        if (dimVals == null || dimVals.isEmpty()) {
            return null;
        }

        // 3. 目标列不能就是维度列；例如“工号123的用户是谁”维度是工号，目标应改成姓名
        targets.remove(Integer.valueOf(dimCol));
        boolean askWho = q.matches(".*(是谁|谁|哪位|什么人|用户是).*");
        if (targets.isEmpty() && askWho) {
            int nameCol = findNameColumn(columns, dimCol);
            if (nameCol >= 0) {
                targets.add(nameCol);
            }
        }
        if (targets.isEmpty()) {
            return null;
        }

        boolean multi = dimVals.size() > 1;
        List<String> outCols = new ArrayList<>();
        if (multi) {
            outCols.add(columns.get(dimCol));
        }
        for (Integer c : targets) {
            if (c != dimCol && columns.get(c) != null) {
                outCols.add(columns.get(c));
            }
        }
        if (outCols.isEmpty()) {
            return null;
        }
        List<List<Object>> outRows = new ArrayList<>();
        StringBuilder summary = new StringBuilder();
        for (String dimVal : dimVals) {
            List<Object> row = findColumnRow(rows, dimCol, dimVal);
            if (row == null) {
                continue;
            }
            List<Object> out = new ArrayList<>();
            if (multi) {
                out.add(dimVal);
            }
            for (Integer c : targets) {
                if (c == dimCol) {
                    continue;
                }
                out.add(c < row.size() ? row.get(c) : null);
            }
            outRows.add(out);
            if (summary.length() > 0) {
                summary.append("；");
            }
            if (askWho) {
                summary.append(columns.get(dimCol)).append(" ").append(dimVal)
                        .append(" 对应的是 ").append(out.isEmpty() ? null : out.get(0));
            } else {
                summary.append(dimVal).append("的").append(columns.get(targets.get(0)))
                        .append("是 ").append(out.isEmpty() ? null : out.get(0));
            }
        }
        if (outRows.isEmpty()) {
            return null;
        }
        summary.append("。");
        Analysis analysis = new Analysis(outCols, outRows,
                "直接读取[" + columns.get(dimCol) + "]中[" + String.join("、", dimVals)
                        + "]对应记录的[" + String.join("、", outCols) + "]字段，未做聚合。", "table");
        analysis.setSummary(summary.toString());
        return analysis;
    }

    /** 目标列被更短的匹配列包含时（姓名工号 vs 姓名/工号），丢弃组合列。 */
    private static boolean shadowedColumn(int c, List<Integer> matched, List<String> columns) {
        String col = columns.get(c);
        if (col == null) {
            return false;
        }
        for (Integer other : matched) {
            if (other == c) {
                continue;
            }
            String o = columns.get(other);
            if (o != null && o.length() < col.length() && col.contains(o)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isIdColumn(String col) {
        if (col == null) {
            return false;
        }
        String s = col.toLowerCase(Locale.ROOT);
        return s.contains("工号") || s.contains("编号") || s.contains("代码")
                || s.contains("编码") || s.contains("id") || s.contains("code")
                || s.contains("no");
    }

    private static int findNameColumn(List<String> columns, int exclude) {
        for (int c = 0; c < columns.size(); c++) {
            if (c == exclude) {
                continue;
            }
            String col = columns.get(c);
            if (col == null) {
                continue;
            }
            String s = col.toLowerCase(Locale.ROOT);
            // “姓名工号”是组合列，不能作为“用户是谁”的答案列
            if (s.contains("姓名") && s.contains("工号")) {
                continue;
            }
            if (s.contains("姓名") || s.contains("名称") || s.contains("用户")
                    || s.contains("name") || s.contains("人员")) {
                return c;
            }
        }
        return -1;
    }

    private static List<Object> findColumnRow(List<List<Object>> rows, int col, String value) {
        for (List<Object> row : rows) {
            if (row != null && col < row.size() && row.get(col) != null
                    && value.equals(String.valueOf(row.get(col)).trim())) {
                return row;
            }
        }
        return null;
    }

    private static Analysis pickColumn(String q, List<String> columns, List<Object> row) {
        for (int c = 0; c < columns.size(); c++) {
            String col = columns.get(c);
            if (col != null && col.length() >= 2 && q.contains(col)) {
                List<String> cols = new ArrayList<>();
                cols.add(col);
                List<List<Object>> rows = new ArrayList<>();
                List<Object> r = new ArrayList<>();
                r.add(row.get(c));
                rows.add(r);
                return new Analysis(cols, rows, "已从指标返回结果中提取[" + col + "]字段值。", "number");
            }
        }
        return null;
    }

    private static int locateValueColumn(String q, List<String> columns, List<List<Object>> rows) {
        for (int c = columns.size() - 1; c >= 1; c--) {
            String col = columns.get(c);
            if (col != null && col.length() >= 2 && q.contains(col)) {
                return c;
            }
        }
        for (int c = columns.size() - 1; c >= 1; c--) {
            for (List<Object> r : rows) {
                if (toDouble(r.get(c)) != null) {
                    return c;
                }
            }
        }
        return -1;
    }

    private static Integer matchMonth(String q) {
        Matcher m = P_MONTH.matcher(q);
        if (m.find()) {
            try {
                int mm = Integer.parseInt(m.group(1));
                if (mm >= 1 && mm <= 12) {
                    return mm;
                }
            } catch (NumberFormatException ignore) {
                // 忽略非法月份
            }
        }
        return null;
    }

    private static List<List<Object>> filterByMonth(List<List<Object>> rows, List<String> columns,
                                                    int month, String q) {
        List<Integer> dateCols = new ArrayList<>();
        for (int c = 0; c < columns.size(); c++) {
            String name = columns.get(c);
            if (name == null) {
                continue;
            }
            boolean wanted = q.contains("完成") || q.contains("结束")
                    ? name.contains("结束") || name.contains("完成")
                    : q.contains("开始") ? name.contains("开始") : true;
            if (wanted) {
                dateCols.add(c);
            }
        }
        if (dateCols.isEmpty()) {
            for (int c = 0; c < columns.size(); c++) {
                dateCols.add(c);
            }
        }
        String cn = month + "月";
        List<List<Object>> out = new ArrayList<>();
        for (List<Object> r : rows) {
            boolean hit = false;
            for (Integer c : dateCols) {
                String v = c < r.size() && r.get(c) != null ? String.valueOf(r.get(c)) : "";
                if (v.matches(".*(?:^|\\D)0?" + month + "(?:\\D|$).*") || v.contains(cn)) {
                    hit = true;
                    break;
                }
            }
            if (hit) {
                out.add(r);
            }
        }
        return out;
    }

    private static List<List<Object>> filterByDim(String q, List<List<Object>> rows) {
        List<List<Object>> out = new ArrayList<>();
        for (List<Object> r : rows) {
            if (r.isEmpty()) {
                continue;
            }
            String dim = String.valueOf(r.get(0));
            if (dim.length() >= 2 && !dim.matches("\\d+") && q.contains(dim)) {
                out.add(r);
            }
        }
        return out.isEmpty() || out.size() == rows.size() ? null : out;
    }

    private static long countTies(List<List<Object>> rows, int idx, double value) {
        long n = 0;
        for (List<Object> r : rows) {
            Double v = toDouble(r.get(idx));
            if (v != null && v == value) {
                n++;
            }
        }
        return n;
    }

    private static int parseTopN(Matcher m) {
        String s = m.group(1) != null ? m.group(1) : m.group(2);
        if (s == null) {
            return 3;
        }
        s = s.trim();
        if (s.matches("\\d+")) {
            int n = Integer.parseInt(s);
            return n > 0 && n <= 100 ? n : 0;
        }
        switch (s) {
            case "一": return 1;
            case "两":
            case "二": return 2;
            case "三": return 3;
            case "四": return 4;
            case "五": return 5;
            case "六": return 6;
            case "七": return 7;
            case "八": return 8;
            case "九": return 9;
            case "十": return 10;
            default: return 0;
        }
    }

    static Double toDouble(Object v) {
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
}
