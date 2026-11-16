package avicit.form.resultshare.service;

import avicit.form.resultshare.common.ResultShareException;
import avicit.form.resultshare.common.ResultSyncSqlGuard;
import avicit.form.resultshare.dto.ResultSyncColumnMeta;
import avicit.form.resultshare.dto.ResultSyncPreviewResponse;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 源 SQL 列探查 / 试运行服务。
 *
 * <p>约定：源 SQL 与目标表同库（{@code lcqd} 数据源），只做<b>只读</b>查询，
 * 不写任何业务表；语句统一包装为内联视图（见 {@link ResultSyncSqlGuard}）。</p>
 *
 * <p>不注入现成的 {@code JdbcTemplate} Bean，而是由 {@link DataSource} 现构造，
 * 避免依赖自动配置；{@link DS} 切面在方法入口压栈，构造出来的 JdbcTemplate 取连接时生效。</p>
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
@Service
@DS("lcqd")
public class ResultSyncColumnProbeService {

    /** 单条探查/预览 SQL 的超时（秒）—— 防跨库/大表拖死连接 */
    private static final int QUERY_TIMEOUT_SECONDS = 30;

    /** 预览默认行数 */
    private static final int PREVIEW_DEFAULT = 20;

    /** 预览行数上限 */
    private static final int PREVIEW_MAX = 100;

    /** 单元格文本最大长度（与 RS_FIELD_VALUE.VALUE_TEXT 对齐，超出部分标记截断） */
    private static final int CELL_MAX_LENGTH = 2000;

    @Autowired
    private DataSource dataSource;

    /**
     * 解析源 SQL 的列元数据（不取数据）。
     *
     * @param sourceSql 源 SQL
     * @return 列元数据列表（按源结果集顺序）
     * @throws ResultShareException SQL 非法或执行失败
     */
    public List<ResultSyncColumnMeta> probe(String sourceSql) {
        final String sql = ResultSyncSqlGuard.probeSql(ResultSyncSqlGuard.normalize(sourceSql));
        try {
            List<ResultSyncColumnMeta> cols = newTemplate().query(
                    new TimeoutStatementCreator(sql),
                    new ResultSetExtractor<List<ResultSyncColumnMeta>>() {
                        @Override
                        public List<ResultSyncColumnMeta> extractData(ResultSet rs) throws SQLException {
                            return readColumns(rs.getMetaData());
                        }
                    });
            if (cols == null || cols.isEmpty()) {
                throw new ResultShareException("源 SQL 未返回任何列，请检查语句");
            }
            return cols;
        } catch (ResultShareException e) {
            throw e;
        } catch (Exception e) {
            throw new ResultShareException("源 SQL 解析失败: " + brief(e));
        }
    }

    /**
     * 试运行：取源 SQL 前 N 行，仅用于人工确认映射是否正确（不写库）。
     *
     * @param sourceSql 源 SQL
     * @param limit     行数（缺省 20，上限 100）
     * @return 列元数据 + 前 N 行
     */
    public ResultSyncPreviewResponse preview(String sourceSql, Integer limit) {
        int n = limit == null || limit <= 0 ? PREVIEW_DEFAULT : Math.min(limit, PREVIEW_MAX);
        final String normalized = ResultSyncSqlGuard.normalize(sourceSql);
        final String sql = ResultSyncSqlGuard.previewSql(normalized, n);

        ResultSyncPreviewResponse resp = new ResultSyncPreviewResponse();
        try {
            List<Map<String, Object>> rows = newTemplate().query(
                    new TimeoutStatementCreator(sql),
                    new ResultSetExtractor<List<Map<String, Object>>>() {
                        @Override
                        public List<Map<String, Object>> extractData(ResultSet rs) throws SQLException {
                            ResultSetMetaData md = rs.getMetaData();
                            int count = md.getColumnCount();
                            List<String> labels = new ArrayList<String>(count);
                            for (int i = 1; i <= count; i++) {
                                labels.add(columnLabel(md, i));
                            }
                            resp.setColumns(readColumns(md));
                            List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
                            while (rs.next()) {
                                Map<String, Object> row = new LinkedHashMap<String, Object>();
                                for (int i = 1; i <= count; i++) {
                                    row.put(labels.get(i - 1), cellValue(rs, i));
                                }
                                out.add(row);
                            }
                            return out;
                        }
                    });
            resp.setRows(rows == null ? new ArrayList<Map<String, Object>>() : rows);
            resp.setRowCount(resp.getRows().size());
            resp.setTruncated(resp.getRowCount() >= n);
            return resp;
        } catch (Exception e) {
            throw new ResultShareException("试运行失败: " + brief(e));
        }
    }

    /**
     * 统计源 SQL 中「主键表达式重复」的键数量。
     *
     * <p>必须为 0：否则 {@code MERGE} 会抛 {@code ORA-30926}（无法得到稳定的源行集合），
     * {@code INSERT ... WHERE NOT EXISTS} 会撞唯一索引 {@code ORA-00001}。
     * 保存配置时前置拦截，比执行时崩掉更友好。</p>
     *
     * @param sourceSql 源 SQL（内部会重新归一化）
     * @param pkExpr    主键表达式（由平台生成，含 {@code RS_SRC.} 前缀）
     * @return 重复键数量
     */
    public long countDuplicateKeys(String sourceSql, String pkExpr) {
        String normalized = ResultSyncSqlGuard.normalize(sourceSql);
        String sql = "SELECT COUNT(*) FROM ( SELECT " + pkExpr + " AS K"
                + " FROM ( " + normalized + " ) " + ResultSyncSqlGuard.SOURCE_ALIAS
                + " GROUP BY " + pkExpr + " HAVING COUNT(*) > 1 )";
        try {
            Long n = newTemplate().query(sql, new ResultSetExtractor<Long>() {
                @Override
                public Long extractData(ResultSet rs) throws SQLException {
                    return rs.next() ? Long.valueOf(rs.getLong(1)) : Long.valueOf(0L);
                }
            });
            return n == null ? 0L : n.longValue();
        } catch (Exception e) {
            throw new ResultShareException("校验源主键唯一性失败: " + brief(e));
        }
    }

    // ==================== 内部辅助 ====================

    private JdbcTemplate newTemplate() {
        return new JdbcTemplate(dataSource);
    }

    private static List<ResultSyncColumnMeta> readColumns(ResultSetMetaData md) throws SQLException {
        int count = md.getColumnCount();
        List<ResultSyncColumnMeta> cols = new ArrayList<ResultSyncColumnMeta>(count);
        for (int i = 1; i <= count; i++) {
            String label = columnLabel(md, i);
            String typeName = safeTypeName(md, i);
            cols.add(new ResultSyncColumnMeta(label, typeName, ResultSyncSqlGuard.suggestFieldType(typeName)));
        }
        return cols;
    }

    private static String columnLabel(ResultSetMetaData md, int index) throws SQLException {
        String label = md.getColumnLabel(index);
        if (label == null || label.trim().isEmpty()) {
            label = md.getColumnName(index);
        }
        return label == null ? ("COL" + index) : label.trim();
    }

    private static String safeTypeName(ResultSetMetaData md, int index) {
        try {
            String t = md.getColumnTypeName(index);
            return t == null ? "" : t;
        } catch (SQLException e) {
            return "";
        }
    }

    /**
     * 单元格取值：统一转字符串，日期格式化，CLOB 截断，二进制不展示。
     */
    private static Object cellValue(ResultSet rs, int index) throws SQLException {
        Object v = rs.getObject(index);
        if (v == null) {
            return null;
        }
        if (v instanceof Timestamp) {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format((Timestamp) v);
        }
        if (v instanceof java.sql.Date) {
            return new SimpleDateFormat("yyyy-MM-dd").format((java.sql.Date) v);
        }
        if (v instanceof Clob) {
            Clob clob = (Clob) v;
            int len = (int) Math.min(clob.length(), CELL_MAX_LENGTH);
            return clob.getSubString(1, len);
        }
        if (v instanceof java.sql.Blob || v instanceof byte[]) {
            return "[二进制内容，不支持预览]";
        }
        String s = String.valueOf(v);
        if (s.length() > CELL_MAX_LENGTH) {
            return s.substring(0, CELL_MAX_LENGTH) + "...(已截断)";
        }
        return s;
    }

    /** 取最内层异常消息，截断到 500 字符，避免把整段堆栈丢给前端 */
    private static String brief(Throwable e) {
        Throwable cur = e;
        while (cur.getCause() != null && cur.getCause() != cur) {
            cur = cur.getCause();
        }
        String msg = cur.getMessage();
        if (msg == null || msg.trim().isEmpty()) {
            msg = cur.getClass().getSimpleName();
        }
        msg = msg.trim();
        return msg.length() > 500 ? msg.substring(0, 500) : msg;
    }

    /**
     * 为语句设置查询超时（JdbcTemplate 无按语句超时的 API）。
     */
    private static final class TimeoutStatementCreator implements PreparedStatementCreator {

        private final String sql;

        private TimeoutStatementCreator(String sql) {
            this.sql = sql;
        }

        @Override
        public PreparedStatement createPreparedStatement(Connection con) throws SQLException {
            PreparedStatement ps = con.prepareStatement(sql);
            ps.setQueryTimeout(QUERY_TIMEOUT_SECONDS);
            return ps;
        }
    }
}
