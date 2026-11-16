package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.dto.DataStandardCatalogCreateRequest;
import avicit.form.datagovernance.dto.DataStandardCatalogUpdateRequest;
import avicit.form.datagovernance.entity.DataStandardCatalog;
import avicit.form.datagovernance.service.IDataStandardCatalogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import java.util.List;

/**
 * 数据标准目录控制器
 *
 * <p>继承 {@link BaseController}，获得通用 CRUD 能力（通过 {@code service} 字段调用），
 * 同时保留原有业务端点。</p>
 *
 * <p><b>迁移说明（P3-4）</b>：addCatalog/updateCatalog 入参由 Map 替换为
 * {@link DataStandardCatalogCreateRequest}/{@link DataStandardCatalogUpdateRequest}，
 * 添加 @Valid 校验。</p>
 *
 * <p><b>规范化整改</b>：Controller 直接调用 Service 的 DTO 重载方法，
 * 移除 Controller 内的 DTO→Map 转换代码及 dtoToMap 私有方法。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-22
 */
@RestController
@RequestMapping("/api/form")
public class DataStandardCatalogController
        extends BaseController<IDataStandardCatalogService, DataStandardCatalog> {

    private static final Logger log = LoggerFactory.getLogger(DataStandardCatalogController.class);

    @Autowired
    private IDataStandardCatalogService catalogService;

    /**
     * 注入 Service 并绑定到父类
     */
    @Autowired
    public void configure() {
        setService(this.catalogService);
    }

    /**
     * 获取目录树
     */
    @GetMapping("/standard-catalog/tree")
    public ApiResponse<List<DataStandardCatalog>> getCatalogTree() {
        log.debug("GET /api/form/standard-catalog/tree");
        List<DataStandardCatalog> tree = catalogService.getCatalogTree();
        return ApiResponse.success(tree);
    }

    /**
     * 分页查询目录
     */
    @GetMapping("/standard-catalog/list")
    public ApiResponse<PageResult<DataStandardCatalog>> getCatalogList(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        log.debug("GET /api/form/standard-catalog/list");
        PageResult<DataStandardCatalog> result = catalogService.getCatalogPage(keyword, pageNum, pageSize);
        return ApiResponse.success(result);
    }

    /**
     * 查询目录详情
     */
    @GetMapping("/standard-catalog/{id}")
    public ApiResponse<DataStandardCatalog> getCatalogDetail(@PathVariable Long id) {
        log.debug("GET /api/form/standard-catalog/{}", id);
        DataStandardCatalog catalog = catalogService.getCatalogDetail(id);
        return ApiResponse.success(catalog);
    }

    /**
     * 新增目录
     * <p>P3-4：入参由 Map 替换为 {@link DataStandardCatalogCreateRequest}，添加 @Valid 校验</p>
     * <p>规范化整改：直接调用 Service 的 DTO 重载方法，移除 Controller 内的 DTO→Map 转换</p>
     */
    @PostMapping("/standard-catalog")
    public ApiResponse<String> addCatalog(@RequestBody @Valid DataStandardCatalogCreateRequest request) {
        log.info("POST /api/form/standard-catalog, catalogName={}", request.getCatalogName());
        catalogService.addCatalog(request);
        return ApiResponse.success("目录创建成功");
    }

    /**
     * 更新目录
     * <p>P3-4：入参由 Map 替换为 {@link DataStandardCatalogUpdateRequest}，添加 @Valid 校验</p>
     * <p>规范化整改：直接调用 Service 的 DTO 重载方法（含 path id），移除 Controller 内的 DTO→Map 转换</p>
     */
    @PutMapping("/standard-catalog/{id}")
    public ApiResponse<String> updateCatalog(@PathVariable Long id, @RequestBody @Valid DataStandardCatalogUpdateRequest request) {
        log.info("PUT /api/form/standard-catalog/{}", id);
        catalogService.updateCatalog(id, request);
        return ApiResponse.success("目录更新成功");
    }

    /**
     * 删除目录
     */
    @DeleteMapping("/standard-catalog/{id}")
    public ApiResponse<String> deleteCatalog(@PathVariable Long id) {
        log.info("DELETE /api/form/standard-catalog/{}", id);
        catalogService.deleteCatalog(id);
        return ApiResponse.success("目录删除成功");
    }
}
