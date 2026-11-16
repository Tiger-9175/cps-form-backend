package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.NotificationMessage;
import avicit.form.datagovernance.service.INotificationMessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 通知消息 Controller
 *
 * <p>继承 {@link BaseController}，暴露通用 CRUD 端点：</p>
 * <ul>
 *   <li>GET  /page       - 分页查询</li>
 *   <li>GET  /list       - 列表查询</li>
 *   <li>GET  /{id}       - 按主键查询</li>
 *   <li>POST /           - 新增</li>
 *   <li>PUT  /           - 更新</li>
 *   <li>DELETE /{id}     - 删除</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@RestController
@RequestMapping("/api/form/notification-message")
public class NotificationMessageController extends BaseController<INotificationMessageService, NotificationMessage> {

    @Autowired
    private INotificationMessageService notificationMessageService;

    /**
     * 注入 Service 并绑定到父类
     */
    @Autowired
    public void configure() {
        setService(this.notificationMessageService);
    }

    /**
     * 分页查询
     * GET /api/form/notification-message/page
     */
    @GetMapping("/page")
    public ApiResponse<PageResult<NotificationMessage>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    /**
     * 列表查询
     * GET /api/form/notification-message/list
     */
    @GetMapping("/list")
    public ApiResponse<java.util.List<NotificationMessage>> list() {
        return doList();
    }

    /**
     * 按主键查询
     * GET /api/form/notification-message/{id}
     */
    @GetMapping("/{id}")
    public ApiResponse<NotificationMessage> getById(@PathVariable Long id) {
        return doGetById(id);
    }

    /**
     * 新增
     * POST /api/form/notification-message
     */
    @PostMapping
    public ApiResponse<?> save(@RequestBody NotificationMessage entity) {
        return doSave(entity);
    }

    /**
     * 更新
     * PUT /api/form/notification-message
     */
    @PutMapping
    public ApiResponse<?> update(@RequestBody NotificationMessage entity) {
        return doUpdate(entity);
    }

    /**
     * 删除
     * DELETE /api/form/notification-message/{id}
     */
    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) {
        return doRemove(id);
    }
}