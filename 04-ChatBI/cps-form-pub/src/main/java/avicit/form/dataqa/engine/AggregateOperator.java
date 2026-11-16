package avicit.form.dataqa.engine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 分组聚合：groupBy + sum/avg/count/min/max。 */
public final class AggregateOperator implements Operator {

    @Override
    public String name() {
        return "aggregate";
    }

    @Override
    public ValidationResult validate(PlanStep step, DataTable input) {
        for (String name : groupBy(step)) {
            if (input.indexOf(name) < 0) {
                return ValidationResult.fail("分组列不存在: " + name);
            }
        }
        for (Map<String, Object> agg : aggregations(step)) {
            String column = text(agg.get("column"));
            if (column != null && !"*".equals(column) && input.indexOf(column) < 0) {
                return ValidationResult.fail("聚合列不存在: " + column);
            }
            String func = text(agg.get("func"));
            if (!isSupported(func)) {
                return ValidationResult.fail("不支持的聚合函数: " + func);
            }
        }
        return ValidationResult.ok();
    }

    @Override
    public DataTable apply(PlanStep step, DataTable input) {
        List<String> groupNames = groupBy(step);
        List<Integer> groupIdx = new ArrayList<>();
        List<ColumnMeta> outCols = new ArrayList<>();
        for (String name : groupNames) {
            int idx = input.indexOf(name);
            groupIdx.add(idx);
            outCols.add(input.getColumns().get(idx));
        }

        List<Map<String, Object>> aggs = aggregations(step);
        if (aggs.isEmpty() && !groupIdx.isEmpty()) {
            Map<String, Object> count = new LinkedHashMap<>();
            count.put("column", "*");
            count.put("func", "count");
            count.put("alias", "行数");
            aggs.add(count);
        }
        List<Integer> aggIdx = new ArrayList<>();
        List<String> funcs = new ArrayList<>();
        for (Map<String, Object> agg : aggs) {
            String column = text(agg.get("column"));
            int idx = column == null || "*".equals(column) ? -1 : input.indexOf(column);
            aggIdx.add(idx);
            funcs.add(text(agg.get("func")).toLowerCase(Locale.ROOT));
            String alias = text(agg.get("alias"));
            if (alias == null) {
                alias = funcs.get(funcs.size() - 1) + "(" + (column == null ? "*" : column) + ")";
            }
            outCols.add(ColumnMeta.of(alias, ColumnType.NUMBER, ColumnRole.MEASURE));
        }

        Map<String, Object[]> groups = new LinkedHashMap<>();
        for (List<Object> row : input.getRows()) {
            StringBuilder key = new StringBuilder();
            for (Integer idx : groupIdx) {
                key.append('\u0001').append(idx >= 0 && idx < row.size()
                        ? EngineValues.str(row.get(idx)) : "");
            }
            String k = key.toString();
            Object[] acc = groups.get(k);
            if (acc == null) {
                acc = new Object[1 + aggs.size() * 4];
                acc[0] = Long.valueOf(0);
                for (int i = 0; i < aggs.size(); i++) {
                    acc[1 + i * 4] = Double.valueOf(0);
                    acc[2 + i * 4] = Long.valueOf(0);
                    acc[3 + i * 4] = null;
                    acc[4 + i * 4] = null;
                }
                groups.put(k, acc);
            }
            acc[0] = ((Long) acc[0]) + 1;
            for (int i = 0; i < aggs.size(); i++) {
                int idx = aggIdx.get(i);
                Object raw = idx >= 0 && idx < row.size() ? row.get(idx) : null;
                Double v = EngineValues.number(raw);
                if (v != null) {
                    acc[1 + i * 4] = ((Double) acc[1 + i * 4]) + v;
                    acc[2 + i * 4] = ((Long) acc[2 + i * 4]) + 1;
                    Comparable<Object> old = (Comparable<Object>) acc[3 + i * 4];
                    if (old == null || v < ((Number) old).doubleValue()) {
                        acc[3 + i * 4] = v;
                    }
                    old = (Comparable<Object>) acc[4 + i * 4];
                    if (old == null || v > ((Number) old).doubleValue()) {
                        acc[4 + i * 4] = v;
                    }
                }
            }
        }

        List<List<Object>> outRows = new ArrayList<>();
        for (Map.Entry<String, Object[]> e : groups.entrySet()) {
            Object[] acc = e.getValue();
            List<Object> out = new ArrayList<>();
            String[] parts = e.getKey().isEmpty() ? new String[0]
                    : e.getKey().substring(1).split("\u0001", -1);
            for (String part : parts) {
                out.add(part);
            }
            for (int i = 0; i < aggs.size(); i++) {
                String func = funcs.get(i);
                double sum = (Double) acc[1 + i * 4];
                long count = (Long) acc[2 + i * 4];
                Object value;
                if ("count".equals(func)) {
                    value = aggIdx.get(i) < 0 ? acc[0] : count;
                } else if ("sum".equals(func)) {
                    value = sum;
                } else if ("avg".equals(func)) {
                    value = count == 0 ? null : sum / count;
                } else if ("min".equals(func)) {
                    value = acc[3 + i * 4];
                } else if ("max".equals(func)) {
                    value = acc[4 + i * 4];
                } else {
                    value = null;
                }
                out.add(value);
            }
            outRows.add(out);
        }
        return input.withColumns(outCols, outRows);
    }

    private boolean isSupported(String func) {
        return "sum".equals(func) || "avg".equals(func) || "count".equals(func)
                || "min".equals(func) || "max".equals(func);
    }

    private List<String> groupBy(PlanStep step) {
        return EngineValues.strings(step.param("groupBy"));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> aggregations(PlanStep step) {
        Object raw = step.param("aggregations");
        if (raw == null) {
            raw = step.param("aggregates");
        }
        List<Map<String, Object>> list = new ArrayList<>();
        if (raw instanceof List) {
            for (Object item : (List<?>) raw) {
                if (item instanceof Map) {
                    list.add((Map<String, Object>) item);
                }
            }
        }
        return list;
    }

    private String text(Object value) {
        return value == null ? null : String.valueOf(value).trim();
    }
}
