package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.chatbi.entity.ChatBiMetricVersion;
import avicit.form.chatbi.entity.ChatBiSemMetric;
import avicit.form.chatbi.service.ChatBiApiExecutor;
import avicit.form.chatbi.service.ChatBiMetricService;
import avicit.form.chatbi.service.ChatBiSqlExecutor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 指标字典管理。 */
@RestController("chatBiMetricController")
@RequestMapping("/api/form/chatbi-metric")
public class ChatBiMetricController {

    private final ChatBiMetricService metricService;
    private final ChatBiSqlExecutor sqlExecutor;

    public ChatBiMetricController(ChatBiMetricService metricService, ChatBiSqlExecutor sqlExecutor) {
        this.metricService = metricService;
        this.sqlExecutor = sqlExecutor;
    }

    @GetMapping("/list")
    public ApiResponse<List<ChatBiSemMetric>> list(HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(metricService.list());
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    /** SQL 模板试运行：只取前 20 行，用于配置页预览。 */
    @PostMapping("/sql/preview")
    public ApiResponse<Map<String, Object>> previewSql(@RequestBody Map<String, String> body,
                                                       HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            long start = System.currentTimeMillis();
            ChatBiApiExecutor.ApiOutcome outcome =
                    sqlExecutor.preview(body.get("sql"), body.get("datasource"));
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("columns", outcome.columns);
            data.put("rows", outcome.rows);
            data.put("rowCount", outcome.rows.size());
            data.put("elapsedMs", System.currentTimeMillis() - start);
            return ApiResponse.success(data);
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    /** 管理端保存 = 提交审批（不直接修改线上指标）。 */
    @PostMapping
    public ApiResponse<ChatBiMetricVersion> save(@RequestBody ChatBiSemMetric metric,
                                                 HttpServletRequest http) {
        return draft(metric, http);
    }

    @PostMapping("/draft")
    public ApiResponse<ChatBiMetricVersion> draft(@RequestBody ChatBiSemMetric metric,
                                                  HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            ChatBiMetricVersion version = metricService.submitDraft(metric, user);
            return ApiResponse.success(version, "已提交审批");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @GetMapping("/pending")
    public ApiResponse<List<ChatBiMetricVersion>> pending(HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(metricService.listPending());
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @GetMapping("/versions")
    public ApiResponse<List<ChatBiMetricVersion>> versions(
            @RequestParam("metricName") String metricName, HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(metricService.listVersions(metricName));
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PostMapping("/versions/{id}/approve")
    public ApiResponse<ChatBiMetricVersion> approve(@PathVariable Long id,
                                                    @RequestBody(required = false) Map<String, String> body,
                                                    HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            String comment = body == null ? null : body.get("comment");
            return ApiResponse.success(metricService.approve(id, user, comment), "已通过");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PostMapping("/versions/{id}/reject")
    public ApiResponse<ChatBiMetricVersion> reject(@PathVariable Long id,
                                                   @RequestBody(required = false) Map<String, String> body,
                                                   HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            String comment = body == null ? null : body.get("comment");
            return ApiResponse.success(metricService.reject(id, user, comment), "已驳回");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PostMapping("/versions/{id}/rollback")
    public ApiResponse<ChatBiMetricVersion> rollback(@PathVariable Long id, HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(metricService.rollback(id, user), "已回滚");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @DeleteMapping("/{metricName}")
    public ApiResponse<Void> delete(@PathVariable String metricName, HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            metricService.delete(metricName, user);
            return ApiResponse.success("已删除");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    /** 指标接口探活（真实调用一次 ENDPOINT）。 */
    @PostMapping("/test")
    public ApiResponse<Map<String, Object>> test(@RequestBody Map<String, String> body,
                                                 HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(metricService.testMetric(
                    body == null ? null : body.get("metricName")));
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PostMapping("/preview-fields")
    public ApiResponse<Map<String, Object>> previewFields(@RequestBody Map<String, String> body,
                                                          HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(metricService.previewFields(
                    body == null ? null : body.get("endpoint")));
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    private static String safeMessage(Exception e) {
        String msg = e.getMessage();
        return msg == null || msg.trim().isEmpty() ? e.getClass().getSimpleName() : msg;
    }
}
