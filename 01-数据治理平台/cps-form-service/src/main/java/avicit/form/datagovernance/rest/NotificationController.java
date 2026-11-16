package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.entity.NotificationMessage;
import avicit.form.datagovernance.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 通知管理 Controller
 *
 * @author datagovernance Team
 * @since 2026-07-21
 */
@RestController
@RequestMapping("/api/form")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    /**
     * 获取通知列表
     */
    @GetMapping("/notification")
    public ApiResponse<List<NotificationMessage>> getNotificationList(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        List<NotificationMessage> notifications = notificationService.getNotificationList(pageNum, pageSize);
        int total = notificationService.countNotifications();
        return ApiResponse.page(notifications, total, pageNum, pageSize);
    }

    /**
     * 获取未读消息数量
     */
    @GetMapping("/notification/unread-count")
    public ApiResponse<Map<String, Object>> getUnreadCount() {
        int count = notificationService.countNotifications();
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("count", count);
        return ApiResponse.success(result);
    }

    /**
     * 标记通知为已读
     */
    @PutMapping("/notification/{id}/read")
    public ApiResponse<?> markAsRead(@PathVariable Long id) {
        notificationService.markAsRead(id);
        return ApiResponse.success("标记成功");
    }

    /**
     * 标记全部为已读
     */
    @PutMapping("/notification/read-all")
    public ApiResponse<?> markAllAsRead() {
        notificationService.markAllAsRead();
        return ApiResponse.success("全部标记成功");
    }
}
