package avicit.form.chatbi.service;

import avicit.form.dataqa.engine.ColumnMeta;
import avicit.form.dataqa.engine.ColumnRole;
import avicit.form.dataqa.engine.ColumnType;
import avicit.form.dataqa.engine.DataTable;
import avicit.form.dataqa.engine.PlanExecutor;
import avicit.form.dataqa.engine.PlanStep;
import avicit.form.dataqa.engine.QueryPlan;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ChatBI 规则编译器：只把可确定的意图编译为通用 QueryPlan。
 * 目前覆盖 share/anomaly；不支持的问法返回 null，继续由旧分析器/LLM 兜底。
 */
@Service
public class ChatBiPlanCompiler {

    private final PlanExecutor executor = new PlanExecutor();

    public Compiled compile(String question, List<String> columns, List<List<Object>> rows) {
        if (question == null || columns == null || rows == null
                || columns.isEmpty() || rows.isEmpty()) {
            return null;
        }
        String q = question.trim();
        int measure = locateMeasure(q, columns, rows);
        if (measure < 0) {
            return null;
        }
        String column = columns.get(measure);
        QueryPlan plan = null;
        String note = null;
        if (q.matches(".*(占比|比例|份额).*")) {
            List<String> groupBy = locateGroup(q, columns, rows, measure);
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("column", column);
            params.put("alias", "占比");
            params.put("percent", true);
            if (!groupBy.isEmpty()) {
                params.put("groupBy", groupBy);
            }
            plan = QueryPlan.of("chatbi", PlanStep.of("share", params));
            note = "统一计划：计算[" + column + "]占比"
                    + (groupBy.isEmpty() ? "。" : "，按[" + String.join("、", groupBy) + "]分组。");
        } else if (q.matches(".*(异常|离群|标准差|zscore|ZScore).*")) {
            double threshold = 3D;
            Matcher m = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*倍").matcher(q);
            if (m.find()) {
                threshold = Double.parseDouble(m.group(1));
            }
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("column", column);
            params.put("threshold", threshold);
            params.put("markColumn", "异常标记");
            params.put("reasonColumn", "异常标记说明");
            plan = QueryPlan.of("chatbi", PlanStep.of("anomaly", params));
            note = "统一计划：按[" + column + "]计算均值与标准差，阈值 "
                    + threshold + " 倍，标记异常行。";
        }
        if (plan == null) {
            return null;
        }
        try {
            DataTable result = executor.execute(plan, table(columns, rows));
            List<String> outColumns = new ArrayList<>();
            for (ColumnMeta c : result.getColumns()) {
                outColumns.add(c.getName());
            }
            return new Compiled(outColumns, result.getRows(), note, plan);
        } catch (RuntimeException e) {
            // 规则编译器失败时回退旧分析器
            return null;
        }
    }

    private static DataTable table(List<String> columns, List<List<Object>> rows) {
        DataTable.Builder builder = DataTable.builder("chatbi");
        for (String name : columns) {
            builder.column(ColumnMeta.of(name, typeOf(columns, rows, columns.indexOf(name)),
                    roleOf(name, columns, rows)));
        }
        return builder.rows(rows).build();
    }

    private static int locateMeasure(String q, List<String> columns, List<List<Object>> rows) {
        for (int i = 0; i < columns.size(); i++) {
            if (q.contains(columns.get(i)) && isNumeric(rows, i)) {
                return i;
            }
        }
        for (int i = 0; i < columns.size(); i++) {
            if (isNumeric(rows, i)) {
                return i;
            }
        }
        return -1;
    }

    private static List<String> locateGroup(String q, List<String> columns,
                                            List<List<Object>> rows, int measure) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < columns.size(); i++) {
            if (i == measure || isNumeric(rows, i)) {
                continue;
            }
            String name = columns.get(i);
            if (q.contains("按" + name) || q.contains("各" + name) || q.contains(name + "占比")) {
                out.add(name);
            }
        }
        return out;
    }

    private static boolean isNumeric(List<List<Object>> rows, int index) {
        for (List<Object> row : rows) {
            if (row != null && index < row.size() && row.get(index) != null) {
                return number(row.get(index)) != null;
            }
        }
        return false;
    }

    private static ColumnType typeOf(List<String> columns, List<List<Object>> rows, int index) {
        for (List<Object> row : rows) {
            if (row != null && index >= 0 && index < row.size() && row.get(index) != null) {
                Object v = row.get(index);
                if (v instanceof Number) {
                    return ColumnType.NUMBER;
                }
                if (String.valueOf(v).matches(".*\\d{4}-\\d{2}.*")) {
                    return ColumnType.DATE;
                }
                return ColumnType.STRING;
            }
        }
        return ColumnType.STRING;
    }

    private static Double number(Object value) {
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value == null) {
            return null;
        }
        try {
            return Double.parseDouble(String.valueOf(value).replace(",", "").trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static ColumnRole roleOf(String name, List<String> columns, List<List<Object>> rows) {
        if (name == null) {
            return ColumnRole.OTHER;
        }
        if (name.contains("时间") || name.contains("日期")) {
            return ColumnRole.TIME;
        }
        int index = columns.indexOf(name);
        return isNumeric(rows, index) ? ColumnRole.MEASURE : ColumnRole.DIMENSION;
    }

    public static final class Compiled {
        private final List<String> columns;
        private final List<List<Object>> rows;
        private final String note;
        private final QueryPlan plan;

        private Compiled(List<String> columns, List<List<Object>> rows,
                         String note, QueryPlan plan) {
            this.columns = columns;
            this.rows = rows;
            this.note = note;
            this.plan = plan;
        }

        public List<String> getColumns() { return columns; }
        public List<List<Object>> getRows() { return rows; }
        public String getNote() { return note; }
        public QueryPlan getPlan() { return plan; }
    }
}
