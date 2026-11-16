package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.service.ChangeNotificationQueryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 变更通知控制器
 * 提供变更通知列表查询、未读计数、标记已读接口
 *
 * @author datagovernance Team
 * @since V3.8.0
 */
@RestController
@RequestMapping("/api/form/change-notification")
public class ChangeNotificationController {

    @Autowired
    private ChangeNotificationQueryService changeNotificationQueryService;

    /**
     * 分页获取变更通知列表
     *
     * @param userName 用户名
     * @param pageNum  页码
     * @param pageSize 每页大小
     * @return 分页通知列表
     */
    @GetMapping("/list")
    public ApiResponse<Map<String, Object>> listNotifications(
            @RequestParam(required = false) String userName,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        Map<String, Object> data = changeNotificationQueryService.listNotifications(userName, pageNum, pageSize);
        return ApiResponse.success(data);
    }

    /**
     * 获取未读通知数量
     *
     * @param userName 用户名
     * @return 未读数
     */
    @GetMapping("/unread-count")
    public ApiResponse<Map<String, Object>> getUnreadCount(
            @RequestParam(required = false) String userName) {
        int count = changeNotificationQueryService.getUnreadCount(userName);
        Map<String, Object> data = new java.util.HashMap<>();
        data.put("count", count);
        return ApiResponse.success(data);
    }

    /**
     * 标记单条通知为已读
     *
     * @param id 通知 ID
     * @return 操作结果
     */
    @PutMapping("/{id}/read")
    public ApiResponse<Object> markAsRead(@PathVariable Long id) {
        changeNotificationQueryService.markAsRead(id);
        return ApiResponse.success("标记已读成功");
    }

    /**
     * 全部标记为已读
     *
     * @param userName 用户名
     * @return 操作结果
     */
    @PutMapping("/read-all")
    public ApiResponse<Map<String, Object>> markAllAsRead(
            @RequestParam(required = false) String userName) {
        int count = changeNotificationQueryService.markAllAsRead(userName);
        Map<String, Object> data = new java.util.HashMap<>();
        data.put("markedCount", count);
        return ApiResponse.success(data);
    }
}
