package avicit.form.chatbi.service;

import avicit.form.chatbi.config.ChatBiProperties;
import avicit.form.chatbi.entity.ChatBiSemMetric;
import com.baomidou.dynamic.datasource.toolkit.DynamicDataSourceContextHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Clob;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLTimeoutException;
import java.sql.Timestamp;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * SQL 模板执行器（只读、参数绑定、限行/超时）。
 *
 * <p>不是 NL2SQL：SQL 由指标负责人配置并审批，模型只负责选指标和填槽位。
 * 数据源默认 lcqd，可通过指标 DATASOURCE 选择 lcqd/dg/rs。</p>
 */
@Service
public class ChatBiSqlExecutor {

    private static final Logger log = LoggerFactory.getLogger(ChatBiSqlExecutor.class);
    private static final int MAX_ROWS = 500;
    private static final int DEFAULT_QUERY_TIMEOUT_SECONDS = 10;
    private static final int DEFAULT_PREVIEW_TIMEOUT_SECONDS = 60;
    private static final Set<String> ALLOWED_DATASOURCES =
            new HashSet<>(Arrays.asList("lcqd", "dg", "rs"));

    private final JdbcTemplate jdbcTemplate;
    private final ChatBiProperties props;

    public ChatBiSqlExecutor(JdbcTemplate jdbcTemplate, ChatBiProperties props) {
        this.jdbcTemplate = jdbcTemplate;
        this.props = props;
    }

    public ChatBiApiExecutor.ApiOutcome execute(ChatBiSemMetric metric) {
        return execute(metric, java.util.Collections.emptyMap());
    }

    public ChatBiApiExecutor.ApiOutcome execute(ChatBiSemMetric metric, Map<String, String> extra) {
        String sql = ChatBiSqlGuard.validate(metric.getExpr());
        String datasource = normalizeDatasource(metric.getDatasource());
        String month = YearMonth.now().toString();
        MapSqlParameterSource params = buildParams(metric, month, extra);
        int timeoutSeconds = queryTimeoutSeconds();

        DynamicDataSourceContextHolder.push(datasource);
        try {
            DataSource ds = jdbcTemplate.getDataSource();
            if (ds == null) {
                throw new IllegalStateException("未配置可用数据源");
            }
            JdbcTemplate jdbc = new JdbcTemplate(ds);
            jdbc.setMaxRows(MAX_ROWS);
            jdbc.setQueryTimeout(timeoutSeconds);
            NamedParameterJdbcTemplate np = new NamedParameterJdbcTemplate(jdbc);
            long start = System.currentTimeMillis();
            ResultSetExtractor<ChatBiApiExecutor.ApiOutcome> extractor = rs -> read(rs, month);
            ChatBiApiExecutor.ApiOutcome outcome = np.query(sql, params, extractor);
            log.info("ChatBI SQL executed: metric={}, datasource={}, rows={}, cost={}ms",
                    metric.getMetricName(), datasource,
                    outcome.rows == null ? 0 : outcome.rows.size(),
                    System.currentTimeMillis() - start);
            return outcome;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            log.warn("ChatBI SQL execute failed: metric={}, datasource={}, timeout={}s, error={}",
                    metric.getMetricName(), datasource, timeoutSeconds, e.getMessage());
            if (isTimeout(e)) {
                throw new IllegalStateException("数仓SQL执行超时（超过 " + timeoutSeconds
                        + " 秒），请优化SQL或缩小查询范围后重试", e);
            }
            throw new IllegalStateException("数仓SQL执行失败: " + briefMessage(e), e);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    /** 试运行：执行前 20 行，用于指标配置页预览。 */
    public ChatBiApiExecutor.ApiOutcome preview(String sql, String datasource) {
        String safe = ChatBiSqlGuard.validate(sql);
        String ds = normalizeDatasource(datasource);
        String month = YearMonth.now().toString();
        ChatBiSemMetric temp = new ChatBiSemMetric();
        MapSqlParameterSource params = buildParams(temp, month, java.util.Collections.emptyMap());
        int timeoutSeconds = previewTimeoutSeconds();
        DynamicDataSourceContextHolder.push(ds);
        try {
            DataSource source = jdbcTemplate.getDataSource();
            if (source == null) {
                throw new IllegalStateException("未配置可用数据源");
            }
            JdbcTemplate jdbc = new JdbcTemplate(source);
            jdbc.setMaxRows(20);
            jdbc.setQueryTimeout(timeoutSeconds);
            NamedParameterJdbcTemplate np = new NamedParameterJdbcTemplate(jdbc);
            ResultSetExtractor<ChatBiApiExecutor.ApiOutcome> extractor = rs -> read(rs, month, 20);
            return np.query(safe, params, extractor);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            log.warn("ChatBI SQL preview failed: datasource={}, timeout={}s, error={}",
                    ds, timeoutSeconds, e.getMessage());
            if (isTimeout(e)) {
                throw new IllegalStateException("SQL试运行超时（超过 " + timeoutSeconds
                        + " 秒），请优化SQL（合并扫描、增加过滤条件或索引）后重试", e);
            }
            throw new IllegalStateException("SQL试运行失败: " + briefMessage(e), e);
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    private int queryTimeoutSeconds() {
        ChatBiProperties.Sql cfg = props == null ? null : props.getSql();
        int value = cfg == null ? 0 : cfg.getQueryTimeoutSeconds();
        return value > 0 ? value : DEFAULT_QUERY_TIMEOUT_SECONDS;
    }

    private int previewTimeoutSeconds() {
        ChatBiProperties.Sql cfg = props == null ? null : props.getSql();
        int value = cfg == null ? 0 : cfg.getPreviewTimeoutSeconds();
        return value > 0 ? value : DEFAULT_PREVIEW_TIMEOUT_SECONDS;
    }

    private static boolean isTimeout(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SQLTimeoutException || t instanceof QueryTimeoutException) {
                return true;
            }
            String msg = t.getMessage();
            if (msg != null && (msg.contains("ORA-01013")
                    || msg.toLowerCase(Locale.ROOT).contains("timeout"))) {
                return true;
            }
            if (t.getCause() == t) {
                break;
            }
        }
        return false;
    }

    /** 去掉 Spring 外层 PreparedStatementCallback 与整段 SQL，只保留数据库错误信息。 */
    private static String briefMessage(Throwable e) {
        String msg = e.getMessage();
        if (msg == null || msg.trim().isEmpty()) {
            return e.getClass().getSimpleName();
        }
        int sqlStart = msg.indexOf("SQL [");
        if (sqlStart >= 0) {
            int sqlEnd = msg.indexOf("]; ", sqlStart);
            if (sqlEnd > 0) {
                msg = msg.substring(sqlEnd + 3);
            }
        }
        int ora = msg.indexOf("ORA-");
        if (ora > 0) {
            msg = msg.substring(ora);
        }
        int nl = msg.indexOf('\n');
        if (nl > 0) {
            msg = msg.substring(0, nl);
        }
        msg = msg.trim();
        if (msg.length() > 300) {
            msg = msg.substring(0, 300) + "…";
        }
        return msg.isEmpty() ? e.getClass().getSimpleName() : msg;
    }

    private static ChatBiApiExecutor.ApiOutcome read(ResultSet rs, String month) throws java.sql.SQLException {
        return read(rs, month, MAX_ROWS);
    }

    private static ChatBiApiExecutor.ApiOutcome read(ResultSet rs, String month, int maxRows) throws java.sql.SQLException {
        ResultSetMetaData md = rs.getMetaData();
        int count = md.getColumnCount();
        List<String> columns = new ArrayList<>();
        Set<String> used = new LinkedHashSet<>();
        for (int i = 1; i <= count; i++) {
            String label = md.getColumnLabel(i);
            if (label == null || label.trim().isEmpty()) {
                label = md.getColumnName(i);
            }
            String name = label == null ? "列" + i : label.trim();
            if (!used.add(name)) {
                int n = 2;
                while (used.contains(name + "#" + n)) {
                    n++;
                }
                name = name + "#" + n;
                used.add(name);
            }
            columns.add(name);
        }
        List<List<Object>> rows = new ArrayList<>();
        while (rs.next() && rows.size() < maxRows) {
            List<Object> row = new ArrayList<>();
            for (int i = 1; i <= count; i++) {
                row.add(normalize(rs.getObject(i)));
            }
            rows.add(row);
        }
        return new ChatBiApiExecutor.ApiOutcome(columns, rows, month);
    }

    private static MapSqlParameterSource buildParams(ChatBiSemMetric metric, String month,
                                                       Map<String, String> extra) {
        YearMonth now = YearMonth.now();
        MapSqlParameterSource params = new MapSqlParameterSource();
        params.addValue("month", month);
        params.addValue("startDate", now.minusMonths(5).atDay(1).toString());
        params.addValue("endDate", now.atEndOfMonth().toString());
        params.addValue("timeRangeStart", now.minusMonths(5).atDay(1).toString());
        params.addValue("timeRangeEnd", now.atEndOfMonth().toString());
        // 会话状态槽位下推：模板里写 :责任人、:owner 等参数即可生效
        if (extra != null) {
            for (Map.Entry<String, String> e : extra.entrySet()) {
                if (e.getKey() != null && e.getValue() != null) {
                    params.addValue(e.getKey(), e.getValue());
                }
            }
        }
        // 指标缺省口径：key=value;key=value
        String defaults = metric.getDefaults();
        if (defaults != null && !defaults.trim().isEmpty()) {
            for (String item : defaults.split(";")) {
                int eq = item.indexOf('=');
                if (eq > 0) {
                    String key = item.substring(0, eq).trim();
                    String value = item.substring(eq + 1).trim();
                    if (!key.isEmpty()) {
                        params.addValue(key, value);
                    }
                }
            }
        }
        return params;
    }

    private static String normalizeDatasource(String datasource) {
        String ds = datasource == null || datasource.trim().isEmpty()
                ? "lcqd" : datasource.trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_DATASOURCES.contains(ds)) {
            throw new IllegalArgumentException("不支持的数据源: " + datasource);
        }
        return ds;
    }

    private static Object normalize(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Clob) {
            try {
                Clob clob = (Clob) value;
                long len = clob.length();
                return clob.getSubString(1, (int) Math.min(len, 4000));
            } catch (Exception e) {
                return null;
            }
        }
        if (value instanceof Timestamp) {
            return value.toString();
        }
        if (value instanceof java.sql.Date) {
            return value.toString();
        }
        if (value instanceof BigDecimal) {
            BigDecimal bd = (BigDecimal) value;
            return bd.scale() <= 0 ? (Object) bd.longValue() : (Object) bd.doubleValue();
        }
        if (value instanceof byte[]) {
            return "(binary)";
        }
        return value;
    }
}
