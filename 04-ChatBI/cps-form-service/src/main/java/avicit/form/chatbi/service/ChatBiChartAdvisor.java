package avicit.form.chatbi.service;

import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** 图表类型兜底推荐（按结果集形状启发式）。 */
@Component
public class ChatBiChartAdvisor {

    private static final Set<String> VALID = new HashSet<>();
    private static final Pattern TIME_HINT = Pattern.compile("(?i)MONTH|DATE|TIME|YEAR|月|日期");

    static {
        VALID.add("bar");
        VALID.add("line");
        VALID.add("pie");
        VALID.add("number");
        VALID.add("table");
    }

    public boolean isValid(String chartType) {
        return chartType != null && VALID.contains(chartType.toLowerCase());
    }

    public String decide(List<String> columns, List<List<Object>> rows) {
        if (columns == null || columns.isEmpty() || rows == null || rows.isEmpty()) {
            return "table";
        }
        if (rows.size() == 1 && columns.size() <= 2) {
            return "number";
        }
        if (columns.size() == 2) {
            String firstCol = columns.get(0);
            if (firstCol != null && TIME_HINT.matcher(firstCol).find()) {
                return "line";
            }
            Set<Object> distinct = new HashSet<>();
            for (List<Object> row : rows) {
                distinct.add(row.get(0));
            }
            return distinct.size() <= 8 ? "pie" : "bar";
        }
        return "table";
    }
}
