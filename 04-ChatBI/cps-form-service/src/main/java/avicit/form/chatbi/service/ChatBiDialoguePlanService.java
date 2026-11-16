package avicit.form.chatbi.service;

import avicit.form.dataqa.engine.ColumnMeta;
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

/**
 * 把会话状态槽位编译成通用 QueryPlan，并交给 v0.1 PlanExecutor 执行。
 * 当前先覆盖 filter；group/aggregate 仍由 ChatBiResultAnalyzer 处理，避免改变现有返回口径。
 */
@Service
public class ChatBiDialoguePlanService {

    private final PlanExecutor executor = new PlanExecutor();

    public QueryPlan buildFilterPlan(String datasetId, List<String> columns,
                                     Map<String, String> filters) {
        QueryPlan.Builder builder = QueryPlan.builder(datasetId);
        if (filters == null || filters.isEmpty() || columns == null) {
            return builder.build();
        }
        for (Map.Entry<String, String> e : filters.entrySet()) {
            if (e.getKey() == null || e.getValue() == null
                    || columns.indexOf(e.getKey()) < 0) {
                continue;
            }
            List<String> values = new ArrayList<>();
            for (String v : e.getValue().split("[、,，]")) {
                if (!v.trim().isEmpty()) {
                    values.add(v.trim());
                }
            }
            if (values.isEmpty()) {
                continue;
            }
            builder.step(PlanStep.of("filter", params(
                    "column", e.getKey(),
                    "operator", values.size() == 1 ? "eq" : "in",
                    "value", values.size() == 1 ? values.get(0) : values)));
        }
        return builder.build();
    }

    public List<List<Object>> applyFilters(String datasetId, List<String> columns,
                                           List<List<Object>> rows, Map<String, String> filters) {
        return applyFilters(buildFilterPlan(datasetId, columns, filters), datasetId, columns, rows);
    }

    public List<List<Object>> applyFilters(QueryPlan plan, String datasetId,
                                           List<String> columns, List<List<Object>> rows) {
        if (plan == null || plan.getSteps().isEmpty()) {
            return rows;
        }
        List<ColumnMeta> metas = new ArrayList<>();
        for (String column : columns) {
            metas.add(ColumnMeta.of(column, typeOf(rows, columns.indexOf(column)),
                    avicit.form.dataqa.engine.ColumnRole.UNKNOWN));
        }
        DataTable table = DataTable.of(datasetId, metas, rows);
        try {
            return executor.execute(plan, table).getRows();
        } catch (RuntimeException e) {
            // 计划失败时保留原表，避免状态槽位阻断既有规则分析
            return rows;
        }
    }

    private static ColumnType typeOf(List<List<Object>> rows, int idx) {
        if (rows == null) {
            return ColumnType.UNKNOWN;
        }
        for (List<Object> row : rows) {
            if (row != null && idx < row.size() && row.get(idx) != null) {
                return ColumnType.infer(row.get(idx));
            }
        }
        return ColumnType.UNKNOWN;
    }

    private static Map<String, Object> params(Object... kv) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            map.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return map;
    }
}
