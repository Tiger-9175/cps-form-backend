package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.dto.BusinessDomainCreateRequest;
import avicit.form.datagovernance.dto.BusinessDomainUpdateRequest;
import avicit.form.datagovernance.dto.NodeTypeEnum;
import avicit.form.datagovernance.dto.TrackTypeEnum;
import avicit.form.datagovernance.entity.BusinessDomain;
import avicit.form.datagovernance.service.IBusinessDomainService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/**
 * 业务域管理 Controller
 *
 * <p>继承 {@link BaseController}，复用通用响应工具；
 * 业务域特有的树形查询、增删改等端点保留原有路径与逻辑。</p>
 *
 * <p><b>迁移说明（P3-4）</b>：addDomain/updateDomain 入参由 Map 替换为
 * {@link BusinessDomainCreateRequest}/{@link BusinessDomainUpdateRequest}，
 * 添加 @Valid 校验。</p>
 *
 * <p><b>规范化整改</b>：Controller 直接调用 Service 的 DTO 重载方法，
 * 移除 Controller 内的 DTO→Map 转换代码及 dtoToMap 私有方法。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-21
 */
@RestController
@RequestMapping("/api/form")
public class BusinessDomainController extends BaseController<IBusinessDomainService, BusinessDomain> {

    @Autowired
    private IBusinessDomainService businessDomainService;

    /**
     * 注入 Service 并绑定到父类
     */
    @Autowired
    public void configure() {
        setService(this.businessDomainService);
    }

    /**
     * 获取业务域树
     * GET /api/form/business-domain/tree
     */
    @GetMapping("/business-domain/tree")
    public ApiResponse<List<BusinessDomain>> getDomainTree() {
        return ApiResponse.success(businessDomainService.getDomainTree());
    }

    /**
     * 获取业务域列表
     * GET /api/form/business-domain/list
     */
    @GetMapping("/business-domain/list")
    public ApiResponse<List<BusinessDomain>> getDomainList() {
        return ApiResponse.success(businessDomainService.getDomainList());
    }

    /**
     * 获取业务域详情
     * GET /api/form/business-domain/{id}
     */
    @GetMapping("/business-domain/{id}")
    public ApiResponse<BusinessDomain> getDomainDetail(@PathVariable Long id) {
        return ApiResponse.success(businessDomainService.getDomainById(id));
    }

    /**
     * 添加业务域
     * POST /api/form/business-domain
     * <p>P3-4：入参由 Map 替换为 {@link BusinessDomainCreateRequest}，添加 @Valid 校验</p>
     * <p>规范化整改：直接调用 Service 的 DTO 重载方法，移除 Controller 内的 DTO→Map 转换</p>
     */
    @PostMapping("/business-domain")
    public ApiResponse<?> addDomain(@RequestBody @Valid BusinessDomainCreateRequest request) {
        businessDomainService.addDomain(request);
        return ApiResponse.success("添加成功");
    }

    /**
     * 修改业务域
     * PUT /api/form/business-domain/{id}
     * <p>P3-4：入参由 Map 替换为 {@link BusinessDomainUpdateRequest}，添加 @Valid 校验</p>
     * <p>规范化整改：直接调用 Service 的 DTO 重载方法（含 path id），移除 Controller 内的 DTO→Map 转换</p>
     */
    @PutMapping("/business-domain/{id}")
    public ApiResponse<?> updateDomain(@PathVariable Long id, @RequestBody @Valid BusinessDomainUpdateRequest request) {
        businessDomainService.updateDomain(id, request);
        return ApiResponse.success("修改成功");
    }

    /**
     * 获取业务域节点类型与轨道类型配置
     * GET /api/form/business-domain/config
     * <p>返回所有节点类型、轨道类型及其约束关系，供前端渲染下拉框和校验。</p>
     */
    @GetMapping("/business-domain/config")
    public ApiResponse<java.util.Map<String, Object>> getDomainConfig() {
        java.util.Map<String, Object> config = new java.util.HashMap<>();
        // 所有节点类型
        java.util.List<java.util.Map<String, Object>> nodeTypes = new java.util.ArrayList<>();
        for (NodeTypeEnum e : NodeTypeEnum.values()) {
            java.util.Map<String, Object> item = new java.util.HashMap<>();
            item.put("code", e.getCode());
            item.put("displayName", e.getDisplayName());
            item.put("level", e.getLevel());
            item.put("isLeaf", e.isLeaf());
            item.put("canBindTable", e.canBindTable());
            nodeTypes.add(item);
        }
        config.put("nodeTypes", nodeTypes);
        // 所有轨道类型
        java.util.List<java.util.Map<String, Object>> trackTypes = new java.util.ArrayList<>();
        for (TrackTypeEnum e : TrackTypeEnum.values()) {
            java.util.Map<String, Object> item = new java.util.HashMap<>();
            item.put("code", e.getCode());
            item.put("displayName", e.getDisplayName());
            trackTypes.add(item);
        }
        config.put("trackTypes", trackTypes);
        return ApiResponse.success(config);
    }

    /**
     * 删除业务域
     * DELETE /api/form/business-domain/{id}
     */
    @DeleteMapping("/business-domain/{id}")
    public ApiResponse<?> deleteDomain(@PathVariable Long id) {
        boolean deleted = businessDomainService.deleteDomain(id);
        if (deleted) {
            return ApiResponse.success("删除成功");
        } else {
            return ApiResponse.fail("该业务域存在子节点或关联表，无法删除");
        }
    }
}
