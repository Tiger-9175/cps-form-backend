package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dto.Asset360ViewVO;
import avicit.form.datagovernance.dto.BusinessObjectCreateRequest;
import avicit.form.datagovernance.dto.BusinessObjectResponse;
import avicit.form.datagovernance.dto.BusinessObjectUpdateRequest;
import avicit.form.datagovernance.entity.BusinessObject;
import avicit.form.datagovernance.service.IBusinessObjectService;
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

import javax.validation.Valid;
import java.util.Map;

/**
 * 业务对象 Controller
 *
 * <p>资产目录核心管理端控制器，提供业务对象的增删改查、管理端列表分页、
 * 业务端目录分页及资产 360° 视图接口。</p>
 *
 * <p><b>路径前缀</b>：/api/form/business-object</p>
 *
 * <p>所有写操作入参使用强类型 DTO + {@link Valid} 校验；
 * 分页接口返回 {@link ApiResponse#page}；异常以 try-catch 包裹返回 fail。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-31
 */
@RestController
@RequestMapping("/api/form")
public class BusinessObjectController {

    @Autowired
    private IBusinessObjectService businessObjectService;

    /**
     * 创建业务对象
     * POST /api/form/business-object
     *
     * @param request 新增请求 DTO
     * @return 新建业务对象详情
     */
    @PostMapping("/business-object")
    public ApiResponse<?> create(@RequestBody @Valid BusinessObjectCreateRequest request) {
        try {
            BusinessObjectResponse data = businessObjectService.create(request);
            return ApiResponse.success(data, "创建成功");
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 更新业务对象
     * PUT /api/form/business-object/{id}
     *
     * @param id      业务对象主键
     * @param request 更新请求 DTO
     * @return 操作结果
     */
    @PutMapping("/business-object/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody @Valid BusinessObjectUpdateRequest request) {
        try {
            businessObjectService.update(id, request);
            return ApiResponse.success("修改成功");
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 删除业务对象
     * DELETE /api/form/business-object/{id}
     *
     * @param id 业务对象主键
     * @return 操作结果
     */
    @DeleteMapping("/business-object/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        try {
            boolean deleted = businessObjectService.delete(id);
            if (deleted) {
                return ApiResponse.success("删除成功");
            }
            return ApiResponse.fail("业务对象不存在，无法删除");
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 获取业务对象详情
     * GET /api/form/business-object/{id}
     *
     * @param id 业务对象主键
     * @return 业务对象详情（含标签、映射表、映射API）
     */
    @GetMapping("/business-object/{id}")
    public ApiResponse<?> getDetail(@PathVariable Long id) {
        try {
            BusinessObjectResponse data = businessObjectService.getDetail(id);
            return ApiResponse.success(data);
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 管理端列表分页查询
     * GET /api/form/business-object/list
     *
     * @param keyword    名称/编码关键字（可选）
     * @param domainId   业务域ID（可选）
     * @param assetLevel 资产分级（可选）
     * @param status     资产状态（可选）
     * @param pageNum    当前页码
     * @param pageSize   每页条数
     * @return 分页列表
     */
    @GetMapping("/business-object/list")
    public ApiResponse<?> list(@RequestParam(required = false) String keyword,
                               @RequestParam(required = false) Long domainId,
                               @RequestParam(required = false) String assetLevel,
                               @RequestParam(required = false) String status,
                               @RequestParam(defaultValue = "1") Integer pageNum,
                               @RequestParam(defaultValue = "20") Integer pageSize) {
        try {
            PageResult<BusinessObject> pr = businessObjectService.list(keyword, domainId, assetLevel,
                    status, pageNum, pageSize);
            return ApiResponse.page(pr.getItems(), (int) pr.getTotal(), pr.getPageNum(), pr.getPageSize());
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 业务端目录分页查询
     * GET /api/form/business-object/catalog
     *
     * @param domainId 业务域ID（可选）
     * @param level    资产分级（可选）
     * @param tagId    标签ID（可选）
     * @param keyword  名称/编码关键字（可选）
     * @param pageNum  当前页码
     * @param pageSize 每页条数
     * @return 分页列表
     */
    @GetMapping("/business-object/catalog")
    public ApiResponse<?> catalog(@RequestParam(required = false) Long domainId,
                                  @RequestParam(required = false) String level,
                                  @RequestParam(required = false) Long tagId,
                                  @RequestParam(required = false) String keyword,
                                  @RequestParam(defaultValue = "1") Integer pageNum,
                                  @RequestParam(defaultValue = "20") Integer pageSize) {
        try {
            PageResult<BusinessObject> pr = businessObjectService.catalogQuery(domainId, level, tagId,
                    keyword, pageNum, pageSize);
            return ApiResponse.page(pr.getItems(), (int) pr.getTotal(), pr.getPageNum(), pr.getPageSize());
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 业务对象统计概览（资产目录 / 资产盘点统计卡片）
     * GET /api/form/business-object/stats
     *
     * @return totalCount / publishedCount / coreCount / importantCount / normalCount / claimedCount
     */
    @GetMapping("/business-object/stats")
    public ApiResponse<?> stats() {
        try {
            return ApiResponse.success(businessObjectService.countStats());
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * 统一资产搜索（P1-4）
     * GET /api/form/business-object/search
     *
     * <p>多字段匹配：业务名称 / 编码 / 业务定义 / 适用场景 / 标签名 / 关联物理表名；
     * 支持按业务域、资产等级、发布状态过滤，按访问量降序返回。</p>
     *
     * @param keyword    关键词（可选）
     * @param domainId   业务域ID（可选）
     * @param assetLevel 资产等级（可选）
     * @param status     发布状态（可选）
     * @param pageNum    当前页码
     * @param pageSize   每页条数
     * @return 分页列表
     */
    @GetMapping("/business-object/search")
    public ApiResponse<?> search(@RequestParam(required = false) String keyword,
                                 @RequestParam(required = false) Long domainId,
                                 @RequestParam(required = false) String assetLevel,
                                 @RequestParam(required = false) String status,
                                 @RequestParam(defaultValue = "1") Integer pageNum,
                                 @RequestParam(defaultValue = "20") Integer pageSize) {
        try {
            PageResult<BusinessObject> pr = businessObjectService.searchAssets(
                    keyword, domainId, assetLevel, status, pageNum, pageSize);
            return ApiResponse.page(pr.getItems(), (int) pr.getTotal(), pr.getPageNum(), pr.getPageSize());
        } catch (Exception e) {
            return ApiResponse.fail("资产搜索失败：" + e.getMessage());
        }
    }

    /**
     * 获取资产 360° 视图
     * GET /api/form/business-object/{id}/asset-360
     *
     * @param id 业务对象主键
     * @return 资产 360° 视图
     */
    @GetMapping("/business-object/{id}/asset-360")
    public ApiResponse<?> getAsset360(@PathVariable Long id) {
        try {
            Asset360ViewVO data = businessObjectService.getAsset360(id);
            return ApiResponse.success(data);
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage());
        }
    }

    /**
     * P0：把「表元数据」同步为「业务对象」，打通资产目录的数据来源。
     *
     * <p>POST /api/form/business-object/sync-from-meta?dryRun=true</p>
     *
     * <p>背景：已登记的 616 张表在 DG_TABLE_BUSINESS_META 里，而资产目录读的是
     * DG_BUSINESS_OBJECT（长期为 0 条），两者之间没有自动建档通道，
     * 导致资产目录的目录/盘点/运营/检索全部空置。</p>
     *
     * <p>幂等：按 BUSINESS_CODE = TABLE_NAME 判断，已存在只更新变化字段，
     * 不覆盖人工维护的负责人、状态、质量分。</p>
     *
     * @param dryRun true=只统计不写库（默认 false）
     * @return { dryRun, metaTotal, created, updated, skipped, failed }
     */
    @PostMapping("/business-object/sync-from-meta")
    public ApiResponse<Map<String, Object>> syncFromMeta(
            @RequestParam(required = false, defaultValue = "false") boolean dryRun) {
        try {
            return ApiResponse.success(businessObjectService.syncAssetsFromTableMeta(dryRun));
        } catch (Exception e) {
            return ApiResponse.fail("同步失败：" + e.getMessage());
        }
    }
}
