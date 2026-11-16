package avicit.form.chatbi.service;

import avicit.form.chatbi.config.ChatBiProperties;
import avicit.form.chatbi.entity.ChatBiSemMetric;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 指标平台 API 执行器：调用指标字典登记的 ENDPOINT，把返回归一化为 columns/rows。
 *
 * <p>支持 7 种返回形态：信封、{columns,rows}、记录数组、二维数组、单值对象、单对象、标量。
 * 额外做三件事：URL 协议/主机白名单、响应体大小上限、列名映射。</p>
 */
@Service
public class ChatBiApiExecutor {

    private static final Logger log = LoggerFactory.getLogger(ChatBiApiExecutor.class);

    private static final List<String> PERIOD_KEYS =
            Arrays.asList("month", "period", "statMonth", "date", "time", "day",
                    "statDate", "stat_date", "月份", "日期");
    private static final List<String> VALUE_KEYS =
            Arrays.asList("value", "val", "amount", "total", "metricValue",
                    "metric_value", "数值", "值");
    private static final List<String> OK_CODES =
            Arrays.asList("0", "200", "true", "ok", "success");

    public static class ApiOutcome {
        public final List<String> columns;
        public final List<List<Object>> rows;
        public final String month;

        public ApiOutcome(List<String> columns, List<List<Object>> rows, String month) {
            this.columns = columns;
            this.rows = rows;
            this.month = month;
        }
    }

    private final RestTemplate restTemplate;
    private final ChatBiProperties props;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ChatBiApiExecutor(@Qualifier("chatBiRestTemplate") RestTemplate restTemplate,
                             ChatBiProperties props) {
        this.restTemplate = restTemplate;
        this.props = props;
    }

    public ApiOutcome execute(ChatBiSemMetric metric, String question) {
        return execute(metric, question, java.util.Collections.emptyMap());
    }

    public ApiOutcome execute(ChatBiSemMetric metric, String question, Map<String, String> extra) {
        return executeAt(metric, resolveMonth(question), extra);
    }

    public ApiOutcome executeAt(ChatBiSemMetric metric, String month) {
        return executeAt(metric, month, java.util.Collections.emptyMap());
    }

    public ApiOutcome executeAt(ChatBiSemMetric metric, String month, Map<String, String> extra) {
        ApiOutcome outcome = callAndParse(metric, month, extra);
        applyColumnMapping(metric, outcome.columns);
        return outcome;
    }

    public ApiOutcome previewFields(ChatBiSemMetric metric) {
        return callAndParse(metric, YearMonth.now().format(DateTimeFormatter.ofPattern("yyyy-MM")));
    }

    private ApiOutcome callAndParse(ChatBiSemMetric metric, String month) {
        return callAndParse(metric, month, java.util.Collections.emptyMap());
    }

    private ApiOutcome callAndParse(ChatBiSemMetric metric, String month, Map<String, String> extra) {
        String url = metric.getEndpoint();
        if (url != null && url.contains("{month}")) {
            url = url.replace("{month}", month);
        }
        if (url != null && extra != null) {
            for (Map.Entry<String, String> e : extra.entrySet()) {
                if (e.getKey() == null || e.getValue() == null) {
                    continue;
                }
                String placeholder = "{" + e.getKey() + "}";
                if (url.contains(placeholder)) {
                    try {
                        url = url.replace(placeholder,
                                java.net.URLEncoder.encode(e.getValue(), "UTF-8"));
                    } catch (Exception ignored) {
                        url = url.replace(placeholder, e.getValue());
                    }
                }
            }
        }
        validateUrl(url);
        log.info("ChatBI metric API call: {} -> {}", metric.getMetricName(), url);
        // 按字节接收再按响应头 charset 解码：避免 StringHttpMessageConverter 默认 ISO-8859-1
        // 把中文列名解成乱码（模拟接口与部分指标平台不带 charset）。
        ResponseEntity<byte[]> resp = restTemplate.getForEntity(url, byte[].class);
        byte[] bytes = resp.getBody();
        if (bytes == null || bytes.length == 0) {
            throw new IllegalStateException("指标API返回为空: " + metric.getMetricName());
        }
        if (bytes.length > props.getMetric().getMaxResponseBytes()) {
            throw new IllegalStateException("指标API响应超过上限 "
                    + props.getMetric().getMaxResponseBytes() + " 字节: " + metric.getMetricName());
        }
        String body = new String(bytes, charsetOf(resp.getHeaders().getContentType()));
        JsonNode root;
        try {
            root = objectMapper.readTree(body);
        } catch (Exception e) {
            throw new IllegalStateException("指标API返回JSON解析失败: " + e.getMessage());
        }
        JsonNode payload = unwrap(root);

        List<String> columns = new ArrayList<>();
        List<List<Object>> rows = new ArrayList<>();
        fill(payload, metric, columns, rows);
        if (columns.isEmpty()) {
            throw new IllegalStateException("指标API返回结构无法识别，未能解析出任何列");
        }
        return new ApiOutcome(columns, rows, resolveMonthOf(root, payload, month));
    }

    /** 响应编码：优先 Content-Type 的 charset，缺省按 UTF-8。 */
    private static java.nio.charset.Charset charsetOf(org.springframework.http.MediaType contentType) {
        if (contentType != null && contentType.getCharset() != null) {
            return contentType.getCharset();
        }
        return java.nio.charset.StandardCharsets.UTF_8;
    }

    /** 协议 + 主机白名单校验（防 SSRF）。 */
    private void validateUrl(String url) {
        if (url == null || url.trim().isEmpty()) {
            throw new IllegalStateException("指标接口地址为空，请在指标字典中维护 ENDPOINT");
        }
        String u = url.trim();
        if (!u.startsWith("http://") && !u.startsWith("https://")) {
            throw new IllegalStateException("指标接口地址必须以 http/https 开头: " + u);
        }
        String allowed = props.getMetric().getAllowedHosts();
        if (allowed == null || allowed.trim().isEmpty()) {
            return;
        }
        String host;
        try {
            host = URI.create(u).getHost();
        } catch (Exception e) {
            throw new IllegalStateException("指标接口地址非法: " + u);
        }
        for (String h : allowed.split(",")) {
            if (h.trim().equalsIgnoreCase(host)) {
                return;
            }
        }
        throw new IllegalStateException("指标接口主机不在白名单内: " + host);
    }

    private static void applyColumnMapping(ChatBiSemMetric metric, List<String> columns) {
        String mapping = metric.getColumnMapping();
        if (mapping == null || mapping.trim().isEmpty() || columns.isEmpty()) {
            return;
        }
        Map<String, String> map = new HashMap<>();
        for (String part : mapping.split("[,，\\n]")) {
            String p = part.trim();
            if (p.isEmpty()) {
                continue;
            }
            int idx = p.indexOf('：');
            if (idx < 0) {
                idx = p.indexOf(':');
            }
            if (idx <= 0 || idx == p.length() - 1) {
                continue;
            }
            map.put(p.substring(0, idx).trim().toLowerCase(Locale.ROOT), p.substring(idx + 1).trim());
        }
        if (map.isEmpty()) {
            return;
        }
        int hits = 0;
        for (int i = 0; i < columns.size(); i++) {
            String cn = map.get(columns.get(i).toLowerCase(Locale.ROOT));
            if (cn != null && !cn.equals(columns.get(i))) {
                columns.set(i, cn);
                hits++;
            }
        }
        if (hits > 0) {
            log.info("ChatBI column mapping applied: {} hits={} ({})",
                    metric.getMetricName(), hits, mapping);
        }
    }

    private static JsonNode unwrap(JsonNode root) {
        JsonNode node = root;
        for (int i = 0; i < 3; i++) {
            failIfError(node);
            if (node == null || !node.isObject()) {
                break;
            }
            JsonNode data = node.get("data");
            if (data == null || data.isNull() || (!data.isObject() && !data.isArray())) {
                break;
            }
            node = data;
        }
        failIfError(node);
        return node;
    }

    private static void failIfError(JsonNode node) {
        if (node == null || !node.isObject()) {
            return;
        }
        boolean envelopeLike = node.has("data") || hasMessage(node);
        if (!envelopeLike) {
            return;
        }
        JsonNode success = node.get("success");
        if (success != null && success.isBoolean() && !success.asBoolean()) {
            throw new IllegalStateException("指标平台返回失败: " + messageOf(node));
        }
        JsonNode code = node.get("code");
        if (code != null && !code.isNull()) {
            String c = code.asText().trim();
            if (!c.isEmpty() && !OK_CODES.contains(c.toLowerCase())) {
                throw new IllegalStateException("指标平台返回错误码 " + c + ": " + messageOf(node));
            }
        }
    }

    private static boolean hasMessage(JsonNode node) {
        for (String k : new String[]{"message", "msg", "error", "errorMsg", "messageText"}) {
            JsonNode v = node.get(k);
            if (v != null && !v.isNull() && !v.asText().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static String messageOf(JsonNode node) {
        for (String k : new String[]{"message", "msg", "error", "errorMsg", "messageText"}) {
            JsonNode v = node.get(k);
            if (v != null && !v.isNull() && !v.asText().isEmpty()) {
                return v.asText();
            }
        }
        return "未知原因";
    }

    private static void fill(JsonNode payload, ChatBiSemMetric metric,
                             List<String> columns, List<List<Object>> rows) {
        if (payload == null || payload.isNull()) {
            return;
        }
        if (payload.isArray()) {
            fillFromArray(payload, metric, columns, rows);
            return;
        }
        if (!payload.isObject()) {
            columns.add(metric.getMetricName());
            rows.add(new ArrayList<>(Arrays.asList(toValue(payload))));
            return;
        }
        JsonNode cols = payload.get("columns");
        JsonNode rws = payload.get("rows");
        if (cols != null && cols.isArray() && rws != null && rws.isArray()) {
            for (JsonNode c : cols) {
                columns.add(c.isObject() ? textOf(c, "name", "field", "label", "columnName") : c.asText());
            }
            fillRows(rws, columns, rows);
            return;
        }
        if (rws != null && rws.isArray()) {
            fillFromArray(rws, metric, columns, rows);
            return;
        }
        String periodKey = firstKey(payload, PERIOD_KEYS);
        JsonNode valueNode = payload.get(firstKey(payload, VALUE_KEYS));
        if (periodKey != null && valueNode != null && valueNode.isNumber()) {
            columns.add("月份".equals(periodKey) || "month".equalsIgnoreCase(periodKey) ? "月份" : periodKey);
            columns.add(metric.getMetricName());
            rows.add(new ArrayList<>(Arrays.asList(toValue(payload.get(periodKey)), toValue(valueNode))));
            return;
        }
        List<String> keys = new ArrayList<>();
        payload.fieldNames().forEachRemaining(keys::add);
        columns.addAll(keys);
        List<Object> row = new ArrayList<>();
        for (String k : keys) {
            row.add(toValue(payload.get(k)));
        }
        rows.add(row);
    }

    private static void fillFromArray(JsonNode array, ChatBiSemMetric metric,
                                      List<String> columns, List<List<Object>> rows) {
        if (array.size() == 0) {
            return;
        }
        JsonNode first = array.get(0);
        if (first.isObject()) {
            Set<String> keys = new LinkedHashSet<>();
            for (JsonNode item : array) {
                if (item.isObject()) {
                    item.fieldNames().forEachRemaining(keys::add);
                }
            }
            columns.addAll(keys);
            for (JsonNode item : array) {
                List<Object> row = new ArrayList<>();
                for (String k : keys) {
                    row.add(item.has(k) ? toValue(item.get(k)) : null);
                }
                rows.add(row);
            }
            return;
        }
        if (first.isArray()) {
            int width = 0;
            for (JsonNode item : array) {
                width = Math.max(width, item.size());
            }
            for (int i = 1; i <= width; i++) {
                columns.add("列" + i);
            }
            for (JsonNode item : array) {
                List<Object> row = new ArrayList<>();
                for (int i = 0; i < item.size(); i++) {
                    row.add(toValue(item.get(i)));
                }
                rows.add(row);
            }
            return;
        }
        columns.add(metric.getMetricName());
        for (JsonNode item : array) {
            rows.add(new ArrayList<>(Arrays.asList(toValue(item))));
        }
    }

    private static void fillRows(JsonNode rws, List<String> columns, List<List<Object>> rows) {
        for (JsonNode item : rws) {
            List<Object> row = new ArrayList<>();
            if (item.isArray()) {
                for (JsonNode cell : item) {
                    row.add(toValue(cell));
                }
            } else if (item.isObject()) {
                for (String k : columns) {
                    row.add(item.has(k) ? toValue(item.get(k)) : null);
                }
            } else {
                row.add(toValue(item));
            }
            rows.add(row);
        }
    }

    private static String firstKey(JsonNode node, List<String> candidates) {
        for (String k : candidates) {
            if (node.has(k) && !node.get(k).isNull()) {
                return k;
            }
        }
        Iterator<String> it = node.fieldNames();
        while (it.hasNext()) {
            String name = it.next();
            for (String k : candidates) {
                if (name.equalsIgnoreCase(k) && !node.get(name).isNull()) {
                    return name;
                }
            }
        }
        return null;
    }

    private static String textOf(JsonNode node, String... keys) {
        for (String k : keys) {
            JsonNode v = node.get(k);
            if (v != null && !v.isNull() && !v.asText().isEmpty()) {
                return v.asText();
            }
        }
        return "";
    }

    private static Object toValue(JsonNode n) {
        if (n == null || n.isNull()) {
            return null;
        }
        if (n.isIntegralNumber()) {
            return n.asLong();
        }
        if (n.isNumber()) {
            return n.asDouble();
        }
        if (n.isBoolean()) {
            return n.asBoolean();
        }
        if (n.isTextual()) {
            return n.asText();
        }
        return n.toString();
    }

    private static String resolveMonthOf(JsonNode root, JsonNode payload, String fallback) {
        for (JsonNode node : Arrays.asList(payload, root)) {
            if (node == null || !node.isObject()) {
                continue;
            }
            String key = firstKey(node, PERIOD_KEYS);
            if (key != null) {
                String m = normalizeMonth(node.get(key).asText());
                if (m != null) {
                    return m;
                }
            }
        }
        String f = normalizeMonth(fallback);
        return f != null ? f : fallback;
    }

    private static String normalizeMonth(String raw) {
        if (raw == null) {
            return null;
        }
        String s = raw.trim();
        if (s.length() >= 7 && s.charAt(4) == '-' && Character.isDigit(s.charAt(0))
                && Character.isDigit(s.charAt(5)) && Character.isDigit(s.charAt(6))) {
            return s.substring(0, 7);
        }
        return null;
    }

    public static String resolveMonth(String question) {
        YearMonth ym;
        if (question != null && (question.contains("上月") || question.contains("上个月")
                || question.contains("上个月份"))) {
            ym = YearMonth.now().minusMonths(1);
        } else {
            ym = YearMonth.now();
        }
        return ym.format(DateTimeFormatter.ofPattern("yyyy-MM"));
    }
}
