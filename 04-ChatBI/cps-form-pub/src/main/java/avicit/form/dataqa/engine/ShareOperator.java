package avicit.form.dataqa.engine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 占比：按全表或分组计算数值列占比。 */
public final class ShareOperator implements Operator {

    @Override
    public String name() {
        return "share";
    }

    @Override
    public ValidationResult validate(PlanStep step, DataTable input) {
        if (input.indexOf(step.string("column")) < 0) {
            return ValidationResult.fail("占比列不存在: " + step.string("column"));
        }
        for (String by : EngineValues.strings(step.param("groupBy"))) {
            if (input.indexOf(by) < 0) {
                return ValidationResult.fail("分组列不存在: " + by);
            }
        }
        return ValidationResult.ok();
    }

    @Override
    public DataTable apply(PlanStep step, DataTable input) {
        int ci = input.indexOf(step.string("column"));
        String alias = step.string("alias");
        if (alias == null || alias.trim().isEmpty()) {
            alias = "占比";
        }
        boolean percent = step.bool("percent", true);
        List<Integer> byIdx = new ArrayList<>();
        for (String by : EngineValues.strings(step.param("groupBy"))) {
            byIdx.add(input.indexOf(by));
        }

        Map<String, Double> totals = new LinkedHashMap<>();
        double all = 0D;
        for (List<Object> row : input.getRows()) {
            Double v = ci < row.size() ? EngineValues.number(row.get(ci)) : null;
            if (v == null) {
                continue;
            }
            all += v;
            String key = key(row, byIdx);
            totals.merge(key, v, Double::sum);
        }

        List<ColumnMeta> outCols = new ArrayList<>(input.getColumns());
        outCols.add(ColumnMeta.of(alias, ColumnType.NUMBER, ColumnRole.OTHER));
        List<List<Object>> outRows = new ArrayList<>();
        for (List<Object> row : input.getRows()) {
            Double v = ci < row.size() ? EngineValues.number(row.get(ci)) : null;
            double total = byIdx.isEmpty() ? all : totals.getOrDefault(key(row, byIdx), 0D);
            Object share = v == null || Math.abs(total) < 1e-12
                    ? null : round2(v / total * (percent ? 100D : 1D));
            List<Object> out = new ArrayList<>(row);
            out.add(share);
            outRows.add(out);
        }
        return input.withColumns(outCols, outRows);
    }

    private static String key(List<Object> row, List<Integer> idx) {
        StringBuilder sb = new StringBuilder();
        for (Integer i : idx) {
            sb.append('\u0001').append(i >= 0 && i < row.size()
                    ? EngineValues.str(row.get(i)) : "");
        }
        return sb.toString();
    }

    private static double round2(double value) {
        return Math.round(value * 100D) / 100D;
    }
}
