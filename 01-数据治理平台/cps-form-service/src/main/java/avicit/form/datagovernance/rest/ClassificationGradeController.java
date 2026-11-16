package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.ClassificationGrade;
import avicit.form.datagovernance.service.IClassificationGradeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 分级定义控制器 (CLASSIFICATION_GRADE)
 * 国家保密法 5 级制：公开/内部/秘密/机密/绝密
 *
 * <p>继承 {@link BaseController}，通过 {@link #service} 字段调用业务层。
 * 端点路径保持向后兼容：</p>
 * <ul>
 *   <li>GET    /                - 查询所有分级定义</li>
 *   <li>GET    /code/{gradeCode} - 按分级编码查询</li>
 *   <li>GET    /{id}            - 按ID查询</li>
 *   <li>POST   /                - 新增分级定义</li>
 *   <li>PUT    /{id}            - 更新分级定义</li>
 *   <li>DELETE /{id}            - 删除分级定义</li>
 * </ul>
 *
 * @author datagovernance Team
 */
@RestController
@RequestMapping("/api/form/classification-grade")
public class ClassificationGradeController
        extends BaseController<IClassificationGradeService, ClassificationGrade> {

    @Autowired
    private IClassificationGradeService classificationGradeService;

    /**
     * 注入 Service 并绑定到父类
     */
    @Autowired
    public void configure() {
        setService(this.classificationGradeService);
    }

    /** 查询所有分级定义 */
    @GetMapping
    public ApiResponse<List<ClassificationGrade>> list() {
        return ApiResponse.success(service.findAll());
    }

    /** 根据分级编码查询 */
    @GetMapping("/code/{gradeCode}")
    public ApiResponse<ClassificationGrade> getByCode(@PathVariable String gradeCode) {
        ClassificationGrade grade = service.findByCode(gradeCode);
        if (grade == null) {
            return ApiResponse.fail("分级编码不存在：" + gradeCode);
        }
        return ApiResponse.success(grade);
    }

    /** 根据ID查询 */
    @GetMapping("/{id}")
    public ApiResponse<ClassificationGrade> getById(@PathVariable Long id) {
        ClassificationGrade grade = service.findById(id);
        if (grade == null) {
            return ApiResponse.fail("分级不存在：" + id);
        }
        return ApiResponse.success(grade);
    }

    /** 新增分级定义 */
    @PostMapping
    public ApiResponse<?> create(@RequestBody ClassificationGrade grade) {
        service.insert(grade);
        return ApiResponse.success("新增成功");
    }

    /** 更新分级定义 */
    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody ClassificationGrade grade) {
        grade.setId(id);
        service.update(grade);
        return ApiResponse.success("更新成功");
    }

    /** 删除分级定义 */
    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        service.delete(id);
        return ApiResponse.success("删除成功");
    }
}
