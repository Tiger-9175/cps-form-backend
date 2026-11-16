package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.entity.ClassificationGrade;

import java.util.List;

/**
 * 分类分级 Service 接口
 *
 * <p>继承 {@link IService}，自动获得通用 CRUD 契约；
 * 同时声明模块自定义的业务方法。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public interface IClassificationGradeService extends IService<ClassificationGrade> {

    /** 查询所有分级定义 */
    List<ClassificationGrade> findAll();

    /** 根据分级编码查询 */
    ClassificationGrade findByCode(String gradeCode);

    /** 根据ID查询 */
    ClassificationGrade findById(Long id);

    /** 新增分级定义 */
    void insert(ClassificationGrade grade);

    /** 更新分级定义 */
    void update(ClassificationGrade grade);

    /** 删除分级定义（含引用检查） */
    boolean delete(Long id);
}
