package avicit.form.chatbinext.sql;

import avicit.form.chatbinext.dto.QueryResult;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

@Service("chatBiNextSqlExecutionService")
@DS("lcqd")
public class SqlExecutionService {

    private final DataSource dataSource;
    private final int maxRows;
    private final int timeoutSeconds;

    public SqlExecutionService(DataSource dataSource,
                               @Value("${chatbi-next.max-rows:50}") int maxRows,
                               @Value("${chatbi-next.query-timeout-seconds:20}") int timeoutSeconds) {
        this.dataSource = dataSource;
        this.maxRows = maxRows <= 0 ? 200 : maxRows;
        this.timeoutSeconds = timeoutSeconds <= 0 ? 20 : timeoutSeconds;
    }

    public QueryResult execute(String sql) {
        long start = System.currentTimeMillis();
        QueryResult result = new QueryResult();
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.setMaxRows(maxRows);
            statement.setQueryTimeout(timeoutSeconds);
            try (ResultSet rs = statement.executeQuery(sql)) {
                ResultSetMetaData meta = rs.getMetaData();
                int count = meta.getColumnCount();
                List<String> columns = new ArrayList<>();
                for (int i = 1; i <= count; i++) {
                    columns.add(meta.getColumnLabel(i));
                }
                result.setColumns(columns);
                List<List<Object>> rows = new ArrayList<>();
                while (rs.next()) {
                    List<Object> row = new ArrayList<>();
                    for (int i = 1; i <= count; i++) {
                        row.add(normalize(rs.getObject(i)));
                    }
                    rows.add(row);
                }
                result.setRows(rows);
                result.setRowCount(rows.size());
            }
        } catch (Exception e) {
            throw new IllegalStateException("SQL 执行失败: " + e.getMessage(), e);
        } finally {
            result.setElapsedMs(System.currentTimeMillis() - start);
        }
        return result;
    }

    private static Object normalize(Object value) {
        if (value instanceof java.sql.Clob) {
            try {
                java.sql.Clob clob = (java.sql.Clob) value;
                return clob.getSubString(1, (int) clob.length());
            } catch (Exception ignored) {
                return null;
            }
        }
        if (value instanceof java.sql.Timestamp) {
            return value.toString();
        }
        if (value instanceof java.sql.Date) {
            return value.toString();
        }
        return value;
    }
}
