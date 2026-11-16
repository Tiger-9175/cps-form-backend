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
 * 变更通知查询服务
 * 提供变更通知列表分页查询、未读计数、标记已读等功能
 *
 * <p>数据来源为 CHANGE_NOTIFICATION 表（V3.9.7 起替换原内存 MOCK_NOTIFICATIONS），
 * 若表不存在则返回空列表。</p>
 *
 * @author datagovernance Team
 * @since V3.8.0
 */
@Service
@DS("lcqd")
public class ChangeNotificationQueryService {

    private static final Logger log = LoggerFactory.getLogger(ChangeNotificationQueryService.class);

    @Autowired(required = false)
    private JdbcTemplate jdbcTemplate;

    /**
     * 分页获取变更通知列表
     *
     * @param userName 用户名
     * @param pageNum  页码
     * @param pageSize 每页大小
     * @return 包含 total、list 的分页结果
     */
    public Map<String, Object> listNotifications(String userName, int pageNum, int pageSize) {
        log.info("查询变更通知列表: userName={}, pageNum={}, pageSize={}", userName, pageNum, pageSize);

        Map<String, Object> result = new HashMap<>();
        if (jdbcTemplate == null) {
            log.warn("JdbcTemplate 未注入，返回空通知列表");
            result.put("total", 0);
            result.put("list", new ArrayList<>());
            result.put("pageNum", pageNum);
            result.put("pageSize", pageSize);
            return result;
        }

        try {
            // 构建查询条件
            StringBuilder whereClause = new StringBuilder("WHERE 1=1");
            List<Object> params = new ArrayList<>();
            if (userName != null && !userName.isEmpty()) {
                whereClause.append(" AND USER_NAME = ?");
                params.add(userName);
            }

            // 查总数
            String countSql = "SELECT COUNT(*) FROM CHANGE_NOTIFICATION " + whereClause;
            int total = jdbcTemplate.queryForObject(countSql, Integer.class, params.toArray());

            // 分页查列表
            String listSql = "SELECT ID AS \"id\", TITLE AS \"title\", CONTENT AS \"content\", "
                    + "CHANGE_TYPE AS \"changeType\", TABLE_NAME AS \"tableName\", "
                    + "USER_NAME AS \"userName\", IS_READ AS \"isRead\", "
                    + "TO_CHAR(CREATE_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"createdAt\", "
                    + "TO_CHAR(UPDATE_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"updatedAt\" "
                    + "FROM CHANGE_NOTIFICATION " + whereClause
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
            log.warn("查询变更通知失败（表 CHANGE_NOTIFICATION 可能不存在）: {}", e.getMessage());
            result.put("total", 0);
            result.put("list", new ArrayList<>());
            result.put("pageNum", pageNum);
            result.put("pageSize", pageSize);
        }
        return result;
    }

    /**
     * 获取未读通知数量
     *
     * @param userName 用户名
     * @return 未读数
     */
    public int getUnreadCount(String userName) {
        log.info("获取未读通知数: userName={}", userName);
        if (jdbcTemplate == null) {
            return 0;
        }
        try {
            String sql = "SELECT COUNT(*) FROM CHANGE_NOTIFICATION WHERE IS_READ = 0";
            List<Object> params = new ArrayList<>();
            if (userName != null && !userName.isEmpty()) {
                sql += " AND USER_NAME = ?";
                params.add(userName);
            }
            return jdbcTemplate.queryForObject(sql, Integer.class, params.toArray());
        } catch (Exception e) {
            log.warn("查询未读通知数失败: {}", e.getMessage());
            return 0;
        }
    }

    /**
     * 标记单条通知为已读
     *
     * @param id 通知 ID
     */
    public void markAsRead(Long id) {
        log.info("标记通知已读: id={}", id);
        if (jdbcTemplate == null) {
            return;
        }
        try {
            jdbcTemplate.update("UPDATE CHANGE_NOTIFICATION SET IS_READ = 1, UPDATE_TIME = SYSDATE WHERE ID = ?", id);
        } catch (Exception e) {
            log.warn("标记通知已读失败: {}", e.getMessage());
        }
    }

    /**
     * 全部标记为已读
     *
     * @param userName 用户名
     * @return 被标记为已读的数量
     */
    public int markAllAsRead(String userName) {
        log.info("全部标记为已读: userName={}", userName);
        if (jdbcTemplate == null) {
            return 0;
        }
        try {
            String sql = "UPDATE CHANGE_NOTIFICATION SET IS_READ = 1, UPDATE_TIME = SYSDATE WHERE IS_READ = 0";
            List<Object> params = new ArrayList<>();
            if (userName != null && !userName.isEmpty()) {
                sql += " AND USER_NAME = ?";
                params.add(userName);
            }
            return jdbcTemplate.update(sql, params.toArray());
        } catch (Exception e) {
            log.warn("全部标记已读失败: {}", e.getMessage());
            return 0;
        }
    }
}
