package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dto.DataSubscriptionCreateRequest;
import avicit.form.datagovernance.entity.DataSubscription;
import avicit.form.datagovernance.service.Nl2sqlService;
import avicit.form.datagovernance.service.NotificationService;
import avicit.form.datagovernance.service.SchemaMonitorService;
import avicit.form.datagovernance.service.SubscriptionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 订阅管理控制器
 *
 * <p>提供数据订阅的列表查询、新增、删除、启停、订阅状态检查等功能</p>
 *
 * <p><b>迁移说明（P3-4）</b>：addSubscription 入参由 Map 替换为
 * {@link DataSubscriptionCreateRequest}，添加 @Valid 校验；
 * Service 层已新增 DTO 重载方法，Controller 直接透传 DTO。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-04
 */
@RestController
@RequestMapping("/api/form/subscription")
public class SubscriptionController {

    @Autowired
    private SubscriptionService subscriptionService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private SchemaMonitorService schemaMonitorService;

    @Autowired
    private Nl2sqlService nl2sqlService;

    /**
     * 获取我的订阅列表
     */
    @GetMapping
    public ApiResponse<List<DataSubscription>> getMySubscriptions(
            @RequestHeader(value = "X-User-Id", required = false, defaultValue = "SYSTEM") String userId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status) {
        List<DataSubscription> list = subscriptionService.getMySubscriptions(userId, keyword, type, status);
        return ApiResponse.page(list, list.size(), 1, list.size());
    }

    /**
     * 新增订阅
     * <p>P3-4：入参由 Map 替换为 {@link DataSubscriptionCreateRequest}，添加 @Valid 校验</p>
     */
    @PostMapping
    public ApiResponse<?> addSubscription(
            @RequestHeader("X-User-Id") String userId,
            @RequestBody @Valid DataSubscriptionCreateRequest request) {
        subscriptionService.addSubscription(userId, request);
        return ApiResponse.success("订阅成功");
    }

    /**
     * 删除订阅
     */
    @DeleteMapping("/{id}")
    public ApiResponse<?> deleteSubscription(
            @RequestHeader("X-User-Id") String userId,
            @PathVariable Long id) {
        subscriptionService.deleteSubscription(id, userId);
        return ApiResponse.success("取消订阅成功");
    }

    /**
     * 切换订阅状态
     */
    @PostMapping("/{id}/toggle")
    public ApiResponse<?> toggleSubscription(
            @RequestHeader("X-User-Id") String userId,
            @PathVariable Long id) {
        subscriptionService.toggleSubscription(id, userId);
        return ApiResponse.success("操作成功");
    }

    /**
     * 检查表订阅状态
     */
    @GetMapping("/check-table")
    public ApiResponse<Map<String, Object>> checkTableSubscription(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam String tableName) {
        boolean subscribed = subscriptionService.checkTableSubscription(tableName, userId);
        Map<String, Object> data = new HashMap<>();
        data.put("subscribed", subscribed);
        return ApiResponse.success(data);
    }

    /**
     * 我的数据工作台聚合视图
     */
    @GetMapping("/workspace/summary")
    public ApiResponse<Map<String, Object>> getWorkspaceSummary(
            @RequestHeader(value = "X-User-Id", defaultValue = "SYSTEM") String userId) {
        Map<String, Object> data = new HashMap<>();
        data.put("subscriptionCount", subscriptionService.countByUser(userId));
        data.put("unreadCount", notificationService.getUnreadCount(userId));
        data.put("recentChanges", schemaMonitorService.getChangesBySubscriber(userId, 5));
        data.put("favoriteCount", nl2sqlService.countFavorites(userId));
        return ApiResponse.success(data);
    }
}
