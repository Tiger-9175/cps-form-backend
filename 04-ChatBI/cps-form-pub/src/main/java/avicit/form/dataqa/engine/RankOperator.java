package avicit.form.dataqa.engine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 排名：按列降序/升序，支持 by 分组，输出稠密排名。 */
public final class RankOperator implements Operator {

    @Override
    public String name() {
        return "rank";
    }

    @Override
    public ValidationResult validate(PlanStep step, DataTable input) {
        if (input.indexOf(step.string("column")) < 0) {
            return ValidationResult.fail("排序列不存在: " + step.string("column"));
        }
        for (String by : EngineValues.strings(step.param("by"))) {
            if (input.indexOf(by) < 0) {
                return ValidationResult.fail("分组列不存在: " + by);
            }
        }
        return ValidationResult.ok();
    }

    @Override
    public DataTable apply(PlanStep step, DataTable input) {
        int ci = input.indexOf(step.string("column"));
        boolean desc = step.bool("desc", true);
        String alias = step.string("alias");
        if (alias == null || alias.trim().isEmpty()) {
            alias = "排名";
        }
        List<Integer> byIdx = new ArrayList<>();
        for (String by : EngineValues.strings(step.param("by"))) {
            byIdx.add(input.indexOf(by));
        }

        Map<String, List<List<Object>>> groups = new LinkedHashMap<>();
        for (List<Object> row : input.getRows()) {
            StringBuilder key = new StringBuilder();
            for (Integer idx : byIdx) {
                key.append('\u0001').append(idx >= 0 && idx < row.size()
                        ? EngineValues.str(row.get(idx)) : "");
            }
            groups.computeIfAbsent(key.toString(), k -> new ArrayList<>()).add(row);
        }

        List<ColumnMeta> outCols = new ArrayList<>(input.getColumns());
        outCols.add(ColumnMeta.of(alias, ColumnType.NUMBER, ColumnRole.OTHER));
        List<List<Object>> outRows = new ArrayList<>();
        Comparator<List<Object>> comparator = (a, b) -> {
            Double av = ci < a.size() ? EngineValues.number(a.get(ci)) : null;
            Double bv = ci < b.size() ? EngineValues.number(b.get(ci)) : null;
            if (av == null && bv == null) {
                return 0;
            }
            if (av == null) {
                return 1;
            }
            if (bv == null) {
                return -1;
            }
            int cmp = Double.compare(av, bv);
            return desc ? -cmp : cmp;
        };
        for (List<List<Object>> group : groups.values()) {
            group.sort(comparator);
            for (int i = 0; i < group.size(); i++) {
                List<Object> row = group.get(i);
                Double current = ci < row.size() ? EngineValues.number(row.get(ci)) : null;
                int rank = 1;
                for (int j = 0; j < i; j++) {
                    Double prev = ci < group.get(j).size()
                            ? EngineValues.number(group.get(j).get(ci)) : null;
                    if (current != null && prev != null && (desc ? prev > current : prev < current)) {
                        rank++;
                    }
                }
                List<Object> out = new ArrayList<>(row);
                out.add(rank);
                outRows.add(out);
            }
        }
        return input.withColumns(outCols, outRows);
    }
}
