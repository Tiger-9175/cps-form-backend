package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.dto.DataSubscriptionCreateRequest;
import avicit.form.datagovernance.dao.DataSubscriptionDao;
import avicit.form.datagovernance.entity.DataSubscription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 数据订阅服务
 *
 * <p>功能描述：</p>
 * <ul>
 *   <li>用户订阅表变更通知</li>
 *   <li>支持取消订阅</li>
 *   <li>支持启用/禁用订阅</li>
 *   <li>检查用户是否已订阅某表</li>
 * </ul>
 *
 * @author 系统生成
 * @since 2026-07-04
 */
@Service
@DS("lcqd")
public class SubscriptionService {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionService.class);

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_INACTIVE = "INACTIVE";

    @Autowired
    private DataSubscriptionDao dataSubscriptionDao;

    /**
     * 获取用户的订阅列表（支持关键字/类型/状态过滤）
     *
     * <p>过滤条件下沉至 DAO 动态 SQL，避免在 Controller 内做内存 Stream 过滤导致无法分页、重复造轮子。</p>
     *
     * @param subscriber 订阅者
     * @param keyword    关键字（按表名模糊匹配，可选）
     * @param type       订阅类型（SUB_TYPE，可选）
     * @param status     订阅状态（STATUS，可选）
     * @return 订阅列表
     */
    public List<DataSubscription> getMySubscriptions(String subscriber, String keyword, String type, String status) {
        log.debug("获取用户订阅列表, subscriber={}, keyword={}, type={}, status={}", subscriber, keyword, type, status);
        return dataSubscriptionDao.findBySubscriberWithFilter(subscriber, keyword, type, status);
    }

    /**
     * 新增订阅
     *
     * @param subscriber 订阅者
     * @param params 订阅参数，包含tableName、subscribeType、notifyChannel
     * @throws IllegalArgumentException 表名或订阅类型为空时抛出
     * @throws RuntimeException 重复订阅时抛出
     */
    public void addSubscription(String subscriber, java.util.Map<String, Object> params) {
        String tableName = (String) params.get("tableName");
        String subscribeType = (String) params.get("subscribeType");
        String notifyChannel = (String) params.get("notifyChannel");

        log.info("新增订阅, subscriber={}, tableName={}, subType={}", subscriber, tableName, subscribeType);

        // 参数校验
        if (tableName == null || tableName.trim().isEmpty()) {
            throw new IllegalArgumentException("表名不能为空");
        }
        if (subscribeType == null || subscribeType.trim().isEmpty()) {
            throw new IllegalArgumentException("订阅类型不能为空");
        }

        // 重复订阅校验
        DataSubscription existing = dataSubscriptionDao.findByTableAndType(tableName, subscribeType, subscriber);
        if (existing != null) {
            throw new DataGovernanceException("您已订阅该表的该类型通知");
        }

        // 构建实体对象
        DataSubscription subscription = new DataSubscription();
        subscription.setSubscriber(subscriber);
        subscription.setTableName(tableName);
        subscription.setSubType(subscribeType);
        subscription.setStatus("ACTIVE");
        subscription.setNotifyChannel(notifyChannel != null ? notifyChannel : "IN_APP");

        dataSubscriptionDao.insert(subscription);
    }

    /**
     * 新增订阅（DTO 入参重载）
     * <p>内部将 DTO 转 Map 后委托给原 Map 方法，保持兼容。</p>
     *
     * @param subscriber 订阅者
     * @param request    数据订阅新增请求 DTO
     */
    public void addSubscription(String subscriber, DataSubscriptionCreateRequest request) {
        Map<String, Object> params = new HashMap<>();
        params.put("tableName", request.getTableName());
        params.put("tableCnName", request.getTableCnName());
        params.put("subscribeType", request.getSubscribeType());
        params.put("notifyChannel", request.getNotifyChannel());
        params.put("status", request.getStatus());
        params.put("subscribeTime", request.getSubscribeTime());
        params.put("subscriber", request.getSubscriber());
        addSubscription(subscriber, params);
    }

    /**
     * 取消订阅
     *
     * @param id 订阅记录ID
     * @param subscriber 订阅者
     * @throws RuntimeException 记录不存在或无权操作时抛出
     */
    public void deleteSubscription(Long id, String subscriber) {
        log.info("取消订阅, id={}, subscriber={}", id, subscriber);
        DataSubscription subscription = dataSubscriptionDao.findById(id);
        if (subscription == null) {
            throw new DataGovernanceException("订阅记录不存在");
        }
        // 权限校验：只能操作自己的订阅
        if (!Objects.equals(subscriber, subscription.getSubscriber())) {
            throw new DataGovernanceException("无权操作他人订阅");
        }
        dataSubscriptionDao.delete(id);
    }

    /**
     * 切换订阅状态（启用/禁用）
     *
     * @param id 订阅记录ID
     * @param subscriber 订阅者
     * @throws RuntimeException 记录不存在或无权操作时抛出
     */
    public void toggleSubscription(Long id, String subscriber) {
        log.info("切换订阅状态, id={}, subscriber={}", id, subscriber);
        DataSubscription subscription = dataSubscriptionDao.findById(id);
        if (subscription == null) {
            throw new DataGovernanceException("订阅记录不存在");
        }
        // 权限校验：只能操作自己的订阅
        if (!Objects.equals(subscriber, subscription.getSubscriber())) {
            throw new DataGovernanceException("无权操作他人订阅");
        }

        // 状态切换：ACTIVE ↔ INACTIVE
        String currentStatus = subscription.getStatus();
        String newStatus = STATUS_ACTIVE.equals(currentStatus) ? STATUS_INACTIVE : STATUS_ACTIVE;
        dataSubscriptionDao.updateStatus(id, newStatus);
    }

    /**
     * 检查用户是否已订阅某表
     *
     * @param tableName 表名
     * @param subscriber 订阅者
     * @return true-已订阅，false-未订阅
     */
    public boolean checkTableSubscription(String tableName, String subscriber) {
        log.debug("检查是否订阅表, tableName={}, subscriber={}", tableName, subscriber);
        // 将过滤下推到 SQL 层：直接查询特定用户+特定表的 ACTIVE 订阅数
        return dataSubscriptionDao.countBySubscriberAndTable(subscriber, tableName) > 0;
    }

    /**
     * 统计用户的订阅数量
     *
     * @param userId 用户ID
     * @return 订阅总数
     */
    public int countByUser(String userId) {
        log.debug("统计用户订阅数, userId={}", userId);
        return dataSubscriptionDao.countByUser(userId);
    }
}
