package avicit.form.dataqa.engine;

import java.util.ArrayList;
import java.util.List;

/** 异常标记：按 zscore 阈值标记异常行，附原因列。 */
public final class AnomalyOperator implements Operator {

    @Override
    public String name() {
        return "anomaly";
    }

    @Override
    public ValidationResult validate(PlanStep step, DataTable input) {
        if (input.indexOf(step.string("column")) < 0) {
            return ValidationResult.fail("异常检测列不存在: " + step.string("column"));
        }
        return ValidationResult.ok();
    }

    @Override
    public DataTable apply(PlanStep step, DataTable input) {
        int ci = input.indexOf(step.string("column"));
        double threshold = number(step.param("threshold"), 3D);
        String mark = text(step.string("markColumn"), "异常标记");
        String reason = text(step.string("reasonColumn"), "异常说明");

        List<Double> values = new ArrayList<>();
        for (List<Object> row : input.getRows()) {
            Double v = ci < row.size() ? EngineValues.number(row.get(ci)) : null;
            if (v != null) {
                values.add(v);
            }
        }
        double mean = mean(values);
        double sd = stddev(values);
        List<ColumnMeta> outCols = new ArrayList<>(input.getColumns());
        outCols.add(ColumnMeta.of(mark, ColumnType.NUMBER, ColumnRole.OTHER));
        outCols.add(ColumnMeta.of(reason, ColumnType.STRING, ColumnRole.OTHER));
        List<List<Object>> outRows = new ArrayList<>();
        for (List<Object> row : input.getRows()) {
            Double v = ci < row.size() ? EngineValues.number(row.get(ci)) : null;
            boolean bad = v != null && sd > 1e-12
                    && Math.abs(v - mean) > threshold * sd;
            List<Object> out = new ArrayList<>(row);
            out.add(bad ? 1 : 0);
            out.add(bad ? "偏离均值超过" + threshold + "倍标准差" : "");
            outRows.add(out);
        }
        return input.withColumns(outCols, outRows);
    }

    private static double mean(List<Double> values) {
        if (values.isEmpty()) {
            return 0D;
        }
        double sum = 0D;
        for (Double v : values) {
            sum += v;
        }
        return sum / values.size();
    }

    private static double stddev(List<Double> values) {
        if (values.size() < 2) {
            return 0D;
        }
        double avg = mean(values);
        double sum = 0D;
        for (Double v : values) {
            double d = v - avg;
            sum += d * d;
        }
        return Math.sqrt(sum / (values.size() - 1));
    }

    private static double number(Object value, double fallback) {
        Double v = EngineValues.number(value);
        return v == null ? fallback : v;
    }

    private static String text(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }
}
