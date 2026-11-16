package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.DataSourceConfig;
import avicit.form.datagovernance.service.IDataSourceConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/form/data-source-config")
public class DataSourceConfigController extends BaseController<IDataSourceConfigService, DataSourceConfig> {
    @Autowired
    private IDataSourceConfigService dataSourceConfigService;

    @Autowired
    public void configure() { setService(this.dataSourceConfigService); }

    @GetMapping("/page")
    public ApiResponse<PageResult<DataSourceConfig>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<DataSourceConfig>> list() { return doList(); }

    @GetMapping("/{id}")
    public ApiResponse<DataSourceConfig> getById(@PathVariable Long id) { return doGetById(id); }

    @PostMapping
    public ApiResponse<?> save(@RequestBody DataSourceConfig entity) { return doSave(entity); }

    @PutMapping
    public ApiResponse<?> update(@RequestBody DataSourceConfig entity) { return doUpdate(entity); }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) { return doRemove(id); }

    @PostMapping("/test-connection/{id}")
    public ApiResponse<?> testConnection(@PathVariable Long id) {
        java.util.Map<String, Object> result = dataSourceConfigService.testConnection(id);
        return ApiResponse.of((Boolean) result.get("success"), result, (String) result.get("message"));
    }

    @GetMapping("/types")
    public ApiResponse<java.util.List<java.util.Map<String, Object>>> types() {
        return success(dataSourceConfigService.getDataSourceTypes());
    }
}
