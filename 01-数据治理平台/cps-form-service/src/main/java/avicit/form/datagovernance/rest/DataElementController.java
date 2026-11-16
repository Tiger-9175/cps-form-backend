package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.entity.DataElement;
import avicit.form.datagovernance.service.DataElementService;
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

import java.util.List;
import java.util.Map;

/**
 * 数据元管理 Controller
 *
 * @author datagovernance Team
 * @since 2026-08-19
 */
@RestController
@RequestMapping("/api/form")
public class DataElementController {

    @Autowired
    private DataElementService dataElementService;

    /** 分页查询数据元列表 */
    @GetMapping("/data-element/list")
    public ApiResponse<List<DataElement>> getList(@RequestParam Map<String, Object> pageQuery) {
        PageResult<DataElement> page = dataElementService.getList(pageQuery);
        return ApiResponse.page(page.getList(), (int) page.getTotal(), page.getPageNum(), page.getPageSize());
    }

    /** 获取数据元详情 */
    @GetMapping("/data-element/{id}")
    public ApiResponse<DataElement> getDetail(@PathVariable Long id) {
        return ApiResponse.success(dataElementService.getDetail(id));
    }

    /** 新增数据元 */
    @PostMapping("/data-element")
    public ApiResponse<?> add(@RequestBody DataElement element) {
        dataElementService.add(element);
        return ApiResponse.success("添加成功");
    }

    /** 更新数据元 */
    @PutMapping("/data-element/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody DataElement element) {
        dataElementService.update(id, element);
        return ApiResponse.success("修改成功");
    }

    /** 删除数据元 */
    @DeleteMapping("/data-element/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        dataElementService.delete(id);
        return ApiResponse.success("删除成功");
    }
}
