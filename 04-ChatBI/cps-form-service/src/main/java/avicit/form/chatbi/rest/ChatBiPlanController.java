package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.dataqa.engine.ColumnMeta;
import avicit.form.dataqa.engine.ColumnRole;
import avicit.form.dataqa.engine.ColumnType;
import avicit.form.dataqa.engine.DataTable;
import avicit.form.dataqa.engine.PlanStep;
import avicit.form.dataqa.engine.PlanValidator;
import avicit.form.dataqa.engine.QueryPlan;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** QueryPlan 校验与 dry-run。 */
@RestController("chatBiPlanController")
@RequestMapping("/api/form/chatbi-plan")
public class ChatBiPlanController {

    private final PlanValidator validator = new PlanValidator();

    @PostMapping("/validate")
    public ApiResponse<Map<String, Object>> validate(@RequestBody Map<String, Object> body,
                                                      HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            PlanValidator.DryRun result = validator.dryRun(requestPlan(body), requestTable(body));
            return ApiResponse.success(payload(result, false));
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @PostMapping("/dry-run")
    public ApiResponse<Map<String, Object>> dryRun(@RequestBody Map<String, Object> body,
                                                    HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            PlanValidator.DryRun result = validator.dryRun(requestPlan(body), requestTable(body));
            return ApiResponse.success(payload(result, true));
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    private static QueryPlan requestPlan(Map<String, Object> body) {
        Object rawSteps = body == null ? null : body.get("steps");
        List<PlanStep> steps = new ArrayList<>();
        if (rawSteps instanceof List) {
            for (Object item : (List<?>) rawSteps) {
                if (!(item instanceof Map)) {
                    continue;
                }
                Map<?, ?> map = (Map<?, ?>) item;
                String op = map.get("op") == null ? null : String.valueOf(map.get("op"));
                Object params = map.get("params");
                Map<String, Object> values = new LinkedHashMap<>();
                if (params instanceof Map) {
                    for (Map.Entry<?, ?> e : ((Map<?, ?>) params).entrySet()) {
                        values.put(String.valueOf(e.getKey()), e.getValue());
                    }
                }
                steps.add(PlanStep.of(op, values));
            }
        }
        String datasetId = body == null || body.get("datasetId") == null
                ? "dry-run" : String.valueOf(body.get("datasetId"));
        return QueryPlan.of(datasetId, steps.toArray(new PlanStep[0]));
    }

    private static DataTable requestTable(Map<String, Object> body) {
        List<ColumnMeta> columns = new ArrayList<>();
        Object rawColumns = body == null ? null : body.get("columns");
        if (rawColumns instanceof List) {
            for (Object item : (List<?>) rawColumns) {
                String name = item instanceof Map
                        ? String.valueOf(((Map<?, ?>) item).get("name"))
                        : String.valueOf(item);
                columns.add(ColumnMeta.of(name, ColumnType.STRING, ColumnRole.UNKNOWN));
            }
        }
        List<List<Object>> rows = new ArrayList<>();
        Object rawRows = body == null ? null : body.get("rows");
        if (rawRows instanceof List) {
            for (Object row : (List<?>) rawRows) {
                if (row instanceof List) {
                    List<Object> values = new ArrayList<>();
                    for (Object value : (List<?>) row) {
                        values.add(value);
                    }
                    rows.add(values);
                }
            }
        }
        return DataTable.of("dry-run", columns, rows);
    }

    private static Map<String, Object> payload(PlanValidator.DryRun result, boolean rows) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("valid", result.isValid());
        data.put("errors", result.getErrors());
        data.put("rowCount", result.getRowCount());
        data.put("elapsedMs", result.getElapsedMs());
        List<String> columns = new ArrayList<>();
        for (ColumnMeta column : result.getColumns()) {
            columns.add(column.getName());
        }
        data.put("columns", columns);
        if (rows) {
            data.put("rows", result.getRows());
        }
        return data;
    }

    private static String message(Exception e) {
        String msg = e.getMessage();
        return msg == null || msg.trim().isEmpty() ? e.getClass().getSimpleName() : msg;
    }
}
