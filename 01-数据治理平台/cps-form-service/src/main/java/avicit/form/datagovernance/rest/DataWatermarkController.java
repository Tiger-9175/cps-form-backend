package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.DataWatermark;
import avicit.form.datagovernance.service.IDataWatermarkService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/form/data-watermark")
public class DataWatermarkController extends BaseController<IDataWatermarkService, DataWatermark> {

    @Autowired
    private IDataWatermarkService dataWatermarkService;

    @Autowired
    public void configure() {
        setService(this.dataWatermarkService);
    }

    @GetMapping("/page")
    public ApiResponse<PageResult<DataWatermark>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<DataWatermark>> list() {
        return doList();
    }

    @GetMapping("/{id}")
    public ApiResponse<DataWatermark> getById(@PathVariable Long id) {
        return doGetById(id);
    }

    @PostMapping
    public ApiResponse<?> save(@RequestBody DataWatermark entity) {
        return doSave(entity);
    }

    @PutMapping
    public ApiResponse<?> update(@RequestBody DataWatermark entity) {
        return doUpdate(entity);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) {
        return doRemove(id);
    }
}
