package avicit.form.datagovernance.mdm.rest;

import avicit.form.datagovernance.mdm.util.MdmUserContext;
import avicit.form.datagovernance.mdm.entity.MdmDomainTag;
import avicit.form.datagovernance.mdm.entity.MdmRecordTag;
import avicit.form.datagovernance.mdm.service.MdmTagService;
import avicit.form.datagovernance.common.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 主数据标签接口（2026-11-23）。
 *
 * <p>标签字典复用【配置与字典 → 标签体系】（{@code DG_ASSET_TAG}），
 * 本控制器只暴露「打标 / 取消 / 查询」与「可打标签列表」。</p>
 *
 * @author datagovernance Team
 */
@RestController
@RequestMapping("/api/form/mdm")
public class MdmTagController {

    private static final Logger log = LoggerFactory.getLogger(MdmTagController.class);

    @Autowired
    private MdmTagService mdmTagService;

    /**
     * 可打标签字典（供前端标签选择器使用）。
     * GET /api/form/mdm/tags/available
     */
    @GetMapping("/tags/available")
    public ApiResponse<List<Map<String, Object>>> availableTags() {
        try {
            return ApiResponse.success(mdmTagService.getAvailableTags());
        } catch (Exception e) {
            log.error("查询可打标签失败", e);
            return ApiResponse.fail("查询标签字典失败：" + e.getMessage());
        }
    }

    /** GET /api/form/mdm/domains/{domainId}/tags */
    @GetMapping("/domains/{domainId}/tags")
    public ApiResponse<List<MdmDomainTag>> domainTags(@PathVariable Long domainId) {
        try {
            return ApiResponse.success(mdmTagService.getDomainTags(domainId));
        } catch (Exception e) {
            log.error("查询域标签失败", e);
            return ApiResponse.fail("查询域标签失败：" + e.getMessage());
        }
    }

    /**
     * 给主数据域打标（全量覆盖）。
     * POST /api/form/mdm/domains/{domainId}/tags
     * body: {"tagIds":[1,2,3], "taggedBy":"admin"}
     */
    @PostMapping("/domains/{domainId}/tags")
    public ApiResponse<Integer> tagDomain(@PathVariable Long domainId,
                                          @RequestBody(required = false) Map<String, Object> body) {
        try {
            List<Long> tagIds = extractTagIds(body);
            // 2026-12-01：打标人由后端从登录上下文取，前端传值仅作显式覆盖
            String taggedBy = MdmUserContext.currentUserOrDefault(
                    body == null ? null : String.valueOf(body.getOrDefault("taggedBy", "")));
            int n = mdmTagService.tagDomain(domainId, tagIds, taggedBy);
            return ApiResponse.success(n, "打标成功");
        } catch (Exception e) {
            log.error("主数据域打标失败", e);
            return ApiResponse.fail("打标失败：" + e.getMessage());
        }
    }

    /** DELETE /api/form/mdm/domains/{domainId}/tags/{tagId} */
    @DeleteMapping("/domains/{domainId}/tags/{tagId}")
    public ApiResponse<Integer> untagDomain(@PathVariable Long domainId, @PathVariable Long tagId) {
        try {
            return ApiResponse.success(mdmTagService.untagDomain(domainId, tagId), "已取消标签");
        } catch (Exception e) {
            log.error("取消域标签失败", e);
            return ApiResponse.fail("取消标签失败：" + e.getMessage());
        }
    }

    /** GET /api/form/mdm/records/{recordId}/tags */
    @GetMapping("/records/{recordId}/tags")
    public ApiResponse<List<MdmRecordTag>> recordTags(@PathVariable Long recordId) {
        try {
            return ApiResponse.success(mdmTagService.getRecordTags(recordId));
        } catch (Exception e) {
            log.error("查询记录标签失败", e);
            return ApiResponse.fail("查询记录标签失败：" + e.getMessage());
        }
    }

    /**
     * 给主数据记录打标（全量覆盖）。
     * POST /api/form/mdm/records/{recordId}/tags
     * body: {"tagIds":[1,2], "taggedBy":"admin"}
     */
    @PostMapping("/records/{recordId}/tags")
    public ApiResponse<Integer> tagRecord(@PathVariable Long recordId,
                                          @RequestBody(required = false) Map<String, Object> body) {
        try {
            List<Long> tagIds = extractTagIds(body);
            // 2026-12-01：打标人由后端从登录上下文取，前端传值仅作显式覆盖
            String taggedBy = MdmUserContext.currentUserOrDefault(
                    body == null ? null : String.valueOf(body.getOrDefault("taggedBy", "")));
            int n = mdmTagService.tagRecord(recordId, tagIds, taggedBy);
            return ApiResponse.success(n, "打标成功");
        } catch (Exception e) {
            log.error("记录打标失败", e);
            return ApiResponse.fail("打标失败：" + e.getMessage());
        }
    }

    /** DELETE /api/form/mdm/records/{recordId}/tags/{tagId} */
    @DeleteMapping("/records/{recordId}/tags/{tagId}")
    public ApiResponse<Integer> untagRecord(@PathVariable Long recordId, @PathVariable Long tagId) {
        try {
            return ApiResponse.success(mdmTagService.untagRecord(recordId, tagId), "已取消标签");
        } catch (Exception e) {
            log.error("取消记录标签失败", e);
            return ApiResponse.fail("取消标签失败：" + e.getMessage());
        }
    }

    /** 从请求体提取 tagIds，兼容数字与字符串两种写法 */
    @SuppressWarnings("unchecked")
    private List<Long> extractTagIds(Map<String, Object> body) {
        if (body == null) return new ArrayList<>();
        Object raw = body.get("tagIds");
        List<Long> out = new ArrayList<>();
        if (raw instanceof List) {
            for (Object o : (List<Object>) raw) {
                if (o == null) continue;
                try {
                    out.add(Long.valueOf(String.valueOf(o)));
                } catch (NumberFormatException ignore) {
                    // 非法标签 ID 直接忽略，不影响其余标签
                }
            }
        }
        return out;
    }
}
