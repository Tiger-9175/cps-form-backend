package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.DataSubscriptionDao;
import avicit.form.datagovernance.dao.NotificationMessageDao;
import avicit.form.datagovernance.entity.DataSubscription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.baomidou.dynamic.datasource.annotation.DS;

@Service
@DS("lcqd")
public class ChangeNotificationService {

    private static final Logger log = LoggerFactory.getLogger(ChangeNotificationService.class);

    @Autowired
    private DataSubscriptionDao dataSubscriptionDao;

    @Autowired
    private NotificationMessageDao notificationMessageDao;

    @Autowired
    private LineageService lineageService;

    /**
     * 业务方法：notifySubscribers。
     *
     * @param tableName String
     * @param tablespace String
     * @param changeType String
     * @param columnName String
     */
    public void notifySubscribers(String tableName, String tablespace, String changeType, String columnName) {
        try {
            // 收集所有受影响表（当前表 + 下游表）
            Set<String> affectedTableSet = new HashSet<>();
            affectedTableSet.add(tableName);
            List<Map<String, Object>> downstream = lineageService.getLineage(tableName, "downstream", 3);
            for (Map<String, Object> node : downstream) {
                String tn = (String) node.get("tableName");
                if (tn != null) {
                    affectedTableSet.add(tn);
                }
            }
            if (affectedTableSet.isEmpty()) {
                return;
            }
            List<String> affectedTables = new ArrayList<>(affectedTableSet);

            // 批量查询：一次性获取所有受影响表的订阅者，替代循环 N+1 查询
            List<DataSubscription> allSubs = dataSubscriptionDao.findByTableNames(affectedTables);
            if (allSubs == null || allSubs.isEmpty()) {
                return;
            }

            // 批量构建通知消息，一次性插入，替代循环单条 insert
            List<Map<String, Object>> messages = new ArrayList<>();
            for (DataSubscription sub : allSubs) {
                String recipient = sub.getSubscriber();
                if (recipient == null) {
                    recipient = "SYSTEM";
                }
                String subTableName = sub.getTableName();
                Map<String, Object> msg = new HashMap<>();
                msg.put("recipient", recipient);
                msg.put("title", "表结构变更通知");
                msg.put("content", tableName + " 发生变更(" + changeType + " " + (columnName != null ? columnName : "") + ")，影响下游表 " + subTableName);
                msg.put("msgType", "STRUCTURE_CHANGE");
                messages.add(msg);
            }

            if (!messages.isEmpty()) {
                notificationMessageDao.batchInsertMessages(messages);
            }
        } catch (Exception e) {
            log.warn("通知订阅者失败: {}", e.getMessage());
        }
    }
}
