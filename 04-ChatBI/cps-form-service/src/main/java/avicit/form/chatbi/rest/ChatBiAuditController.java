package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.common.PageResult;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.chatbi.entity.ChatBiQueryLog;
import avicit.form.chatbi.service.ChatBiAuditService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/** 问答审计：分页明细 + 统计。 */
@RestController("chatBiAuditController")
@RequestMapping("/api/form/chatbi-audit")
public class ChatBiAuditController {

    private final ChatBiAuditService auditService;

    public ChatBiAuditController(ChatBiAuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping("/page")
    public ApiResponse<ChatBiQueryLog> page(@RequestParam(defaultValue = "1") int pageNum,
                                            @RequestParam(defaultValue = "20") int pageSize,
                                            @RequestParam(required = false) String status,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String userId,
                                            @RequestParam(required = false) String deptId,
                                            @RequestParam(required = false) String startTime,
                                            @RequestParam(required = false) String endTime,
                                            HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            PageResult<ChatBiQueryLog> page = auditService.page(
                    pageNum, pageSize, status, keyword, userId, deptId, startTime, endTime);
            return ApiResponse.page(page.getItems(), (int) page.getTotal(),
                    page.getPageNum(), page.getPageSize());
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> stats(HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(auditService.stats());
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    private static String safeMessage(Exception e) {
        String msg = e.getMessage();
        return msg == null || msg.trim().isEmpty() ? e.getClass().getSimpleName() : msg;
    }
}
