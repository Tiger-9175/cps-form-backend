package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.entity.BusinessTag;
import avicit.form.datagovernance.service.IBusinessTagService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 业务标签 REST 接口
 *
 * <p>独立 Controller 风格（不继承 BaseController），直接注入 Service。
 * 前端调用路径 baseURL=/api/form，API_URL=/business-tag/。</p>
 *
 * <p>端点清单：</p>
 * <ul>
 *   <li>GET    /list      — 获取标签列表（支持 tagType、keyword 可选过滤）</li>
 *   <li>GET    /{id}      — 获取标签详情</li>
 *   <li>POST   /          — 创建标签</li>
 *   <li>PUT    /{id}      — 更新标签</li>
 *   <li>DELETE /{id}      — 删除标签</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-08-12
 */
@RestController
@RequestMapping("/api/form/business-tag")
public class BusinessTagController {

    @Autowired
    private IBusinessTagService businessTagService;

    /**
     * 获取业务标签列表
     *
     * @param tagType 标签类型（可选过滤：BUSINESS/SECURITY/TECHNICAL）
     * @param keyword 关键字（可选，模糊匹配标签名称或编码）
     * @return 标签列表
     */
    @GetMapping("/list")
    public ApiResponse<List<BusinessTag>> list(
            @RequestParam(required = false) String tagType,
            @RequestParam(required = false) String keyword) {
        List<BusinessTag> list = businessTagService.findByCondition(tagType, keyword);
        return ApiResponse.success(list);
    }

    /**
     * 获取业务标签详情
     *
     * @param id 标签主键
     * @return 标签对象
     */
    @GetMapping("/{id}")
    public ApiResponse<BusinessTag> getById(@PathVariable Long id) {
        BusinessTag tag = businessTagService.getById(id);
        if (tag == null) {
            return ApiResponse.fail("标签不存在");
        }
        return ApiResponse.success(tag);
    }

    /**
     * 创建业务标签
     *
     * @param tag 标签对象（请求体）
     * @return 操作结果
     */
    @PostMapping("/")
    public ApiResponse<?> create(@RequestBody BusinessTag tag) {
        try {
            // 前端创建时未传 status，默认启用；避免 Oracle 对 null 参数无法推断列类型
            if (tag.getStatus() == null || tag.getStatus().isEmpty()) {
                tag.setStatus("ACTIVE");
            }
            boolean ok = businessTagService.save(tag);
            return ok ? ApiResponse.success("创建成功") : ApiResponse.fail("创建失败");
        } catch (RuntimeException e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 更新业务标签
     *
     * @param id  标签主键（路径参数）
     * @param tag 标签对象（请求体）
     * @return 操作结果
     */
    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody BusinessTag tag) {
        try {
            tag.setId(id);
            boolean ok = businessTagService.updateById(tag);
            return ok ? ApiResponse.success("更新成功") : ApiResponse.fail("更新失败");
        } catch (RuntimeException e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 删除业务标签
     *
     * @param id 标签主键
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        try {
            boolean ok = businessTagService.removeById(id);
            return ok ? ApiResponse.success("删除成功") : ApiResponse.fail("删除失败");
        } catch (RuntimeException e) {
            return ApiResponse.fail(e.getMessage());
        }
    }
}
