package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 查询历史服务
 * 提供查询历史的分页列表、单条删除、清空全部功能
 *
 * <p>数据来源为 QUERY_HISTORY 表（V3.9.7 起替换原内存 MOCK_HISTORY），
 * 若表不存在则返回空列表。</p>
 *
 * @author datagovernance Team
 * @since V3.8.0
 */
@Service
@DS("lcqd")
public class QueryHistoryService {

    private static final Logger log = LoggerFactory.getLogger(QueryHistoryService.class);

    @Autowired(required = false)
    private JdbcTemplate jdbcTemplate;

    /**
     * 分页获取查询历史列表
     *
     * @param userName 用户名
     * @param pageNum  页码
     * @param pageSize 每页大小
     * @return 包含 total、list 的分页结果
     */
    public Map<String, Object> listHistory(String userName, int pageNum, int pageSize) {
        log.info("查询历史列表: userName={}, pageNum={}, pageSize={}", userName, pageNum, pageSize);

        Map<String, Object> result = new HashMap<>();
        if (jdbcTemplate == null) {
            log.warn("JdbcTemplate 未注入，返回空查询历史列表");
            result.put("total", 0);
            result.put("list", new ArrayList<>());
            result.put("pageNum", pageNum);
            result.put("pageSize", pageSize);
            return result;
        }

        try {
            StringBuilder whereClause = new StringBuilder("WHERE 1=1");
            List<Object> params = new ArrayList<>();
            if (userName != null && !userName.isEmpty()) {
                whereClause.append(" AND USER_NAME = ?");
                params.add(userName);
            }

            // 总数
            String countSql = "SELECT COUNT(*) FROM QUERY_HISTORY " + whereClause;
            int total = jdbcTemplate.queryForObject(countSql, Integer.class, params.toArray());

            // 分页列表
            String listSql = "SELECT ID AS \"id\", USER_NAME AS \"userName\", "
                    + "QUERY_TEXT AS \"queryText\", QUERY_TYPE AS \"queryType\", "
                    + "EXECUTION_TIME AS \"executionTime\", ROW_COUNT AS \"rowCount\", "
                    + "CASE WHEN SUCCESS = 1 THEN 1 ELSE 0 END AS \"success\", "
                    + "ERROR_MESSAGE AS \"errorMessage\", "
                    + "TO_CHAR(CREATE_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"createdAt\", "
                    + "TO_CHAR(UPDATE_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"updatedAt\" "
                    + "FROM QUERY_HISTORY " + whereClause
                    + " ORDER BY CREATE_TIME DESC "
                    + "OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
            params.add((pageNum - 1) * pageSize);
            params.add(pageSize);
            List<Map<String, Object>> list = jdbcTemplate.queryForList(listSql, params.toArray());

            result.put("total", total);
            result.put("list", list);
            result.put("pageNum", pageNum);
            result.put("pageSize", pageSize);
        } catch (Exception e) {
            log.warn("查询历史列表失败（表 QUERY_HISTORY 可能不存在）: {}", e.getMessage());
            result.put("total", 0);
            result.put("list", new ArrayList<>());
            result.put("pageNum", pageNum);
            result.put("pageSize", pageSize);
        }
        return result;
    }

    /**
     * 删除单条查询历史记录
     *
     * @param id 记录 ID
     * @return 是否删除成功
     */
    public boolean deleteHistory(Long id) {
        log.info("删除查询历史: id={}", id);
        if (jdbcTemplate == null) {
            return false;
        }
        try {
            int rows = jdbcTemplate.update("DELETE FROM QUERY_HISTORY WHERE ID = ?", id);
            return rows > 0;
        } catch (Exception e) {
            log.warn("删除查询历史失败: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 清空指定用户的所有查询历史
     *
     * @param userName 用户名
     * @return 被清空的记录数
     */
    public int clearHistory(String userName) {
        log.info("清空查询历史: userName={}", userName);
        if (jdbcTemplate == null) {
            return 0;
        }
        try {
            if (userName == null || userName.isEmpty()) {
                // 清空全部
                int count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM QUERY_HISTORY", Integer.class);
                jdbcTemplate.update("DELETE FROM QUERY_HISTORY");
                return count;
            } else {
                int count = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM QUERY_HISTORY WHERE USER_NAME = ?", Integer.class, userName);
                jdbcTemplate.update("DELETE FROM QUERY_HISTORY WHERE USER_NAME = ?", userName);
                return count;
            }
        } catch (Exception e) {
            log.warn("清空查询历史失败: {}", e.getMessage());
            return 0;
        }
    }
}
