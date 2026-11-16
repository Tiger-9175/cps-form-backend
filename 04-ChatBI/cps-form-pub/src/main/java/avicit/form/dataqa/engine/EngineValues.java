package avicit.form.dataqa.engine;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** 引擎内部值转换与比较，保证算子不依赖具体数据源实现。 */
final class EngineValues {

    private EngineValues() {
    }

    static String str(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    static Double number(Object value) {
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value == null) {
            return null;
        }
        try {
            return Double.parseDouble(String.valueOf(value).trim().replace(",", ""));
        } catch (Exception e) {
            return null;
        }
    }

    static Long integer(Object value) {
        Double d = number(value);
        return d == null ? null : d.longValue();
    }

    static List<String> strings(Object value) {
        List<String> list = new ArrayList<>();
        if (value instanceof Collection) {
            for (Object v : (Collection<?>) value) {
                if (v != null) {
                    list.add(String.valueOf(v).trim());
                }
            }
        } else if (value instanceof Object[]) {
            for (Object v : (Object[]) value) {
                if (v != null) {
                    list.add(String.valueOf(v).trim());
                }
            }
        } else if (value != null) {
            String text = String.valueOf(value);
            for (String part : text.split(",")) {
                if (!part.trim().isEmpty()) {
                    list.add(part.trim());
                }
            }
        }
        return list;
    }

    static int compare(Object left, Object right) {
        Double l = number(left);
        Double r = number(right);
        if (l != null && r != null) {
            return Double.compare(l, r);
        }
        return str(left).compareTo(str(right));
    }

    static boolean equalsValue(Object left, Object right) {
        Double l = number(left);
        Double r = number(right);
        if (l != null && r != null) {
            return Double.compare(l, r) == 0;
        }
        return str(left).equalsIgnoreCase(str(right));
    }
}
