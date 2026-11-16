package avicit.form.dataqa.engine;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** 一个结构化算子步骤，来源可以是规则编译器或 LLM Planner。 */
public final class PlanStep {

    private final String op;
    private final Map<String, Object> params;

    private PlanStep(String op, Map<String, Object> params) {
        if (op == null || op.trim().isEmpty()) {
            throw new IllegalArgumentException("算子名不能为空");
        }
        this.op = op.trim().toLowerCase();
        this.params = Collections.unmodifiableMap(params == null
                ? new LinkedHashMap<>() : new LinkedHashMap<>(params));
    }

    public static PlanStep of(String op) {
        return new PlanStep(op, null);
    }

    public static PlanStep of(String op, Map<String, Object> params) {
        return new PlanStep(op, params);
    }

    public PlanStep with(String key, Object value) {
        Map<String, Object> copy = new LinkedHashMap<>(params);
        copy.put(key, value);
        return new PlanStep(op, copy);
    }

    public String getOp() { return op; }
    public Map<String, Object> getParams() { return params; }

    public Object param(String key) {
        return params.get(key);
    }

    public String string(String key) {
        Object v = params.get(key);
        return v == null ? null : String.valueOf(v);
    }

    public boolean bool(String key, boolean defaultValue) {
        Object v = params.get(key);
        if (v instanceof Boolean) {
            return (Boolean) v;
        }
        return v == null ? defaultValue : Boolean.parseBoolean(String.valueOf(v));
    }

    public int intValue(String key, int defaultValue) {
        Object v = params.get(key);
        if (v instanceof Number) {
            return ((Number) v).intValue();
        }
        try {
            return v == null ? defaultValue : Integer.parseInt(String.valueOf(v));
        } catch (Exception e) {
            return defaultValue;
        }
    }
}
