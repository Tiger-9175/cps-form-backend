package avicit.form.dataqa.engine;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** 算子注册表：白名单机制，计划只能调用已注册算子。 */
public final class OperatorRegistry {

    private final Map<String, Operator> operators = new LinkedHashMap<>();

    public static OperatorRegistry defaults() {
        OperatorRegistry registry = new OperatorRegistry();
        registry.register(new FilterOperator());
        registry.register(new ProjectOperator());
        registry.register(new AggregateOperator());
        registry.register(new GroupOperator());
        registry.register(new SortOperator());
        registry.register(new LimitOperator());
        registry.register(new RankOperator());
        registry.register(new DeriveOperator());
        registry.register(new ShareOperator());
        registry.register(new AnomalyOperator());
        return registry;
    }

    public OperatorRegistry register(Operator operator) {
        if (operator == null || operator.name() == null) {
            return this;
        }
        operators.put(operator.name().toLowerCase(Locale.ROOT), operator);
        return this;
    }

    public Operator get(String name) {
        return name == null ? null : operators.get(name.toLowerCase(Locale.ROOT));
    }

    public boolean contains(String name) {
        return get(name) != null;
    }

    public Map<String, Operator> all() {
        return Collections.unmodifiableMap(operators);
    }
}
