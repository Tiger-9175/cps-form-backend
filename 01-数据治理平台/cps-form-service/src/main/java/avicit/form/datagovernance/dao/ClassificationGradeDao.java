package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.ClassificationGrade;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;

/**
 * 分级定义 DAO 接口 (CLASSIFICATION_GRADE)。
 * 继承 {@link ClassificationGradeMapper} 以合并通用 CRUD 与自定义业务查询，
 * 消除 ServiceImpl 中的双 DAO 注入（V5.5 双 DAO 合并）。
 */
@Mapper
public interface ClassificationGradeDao extends ClassificationGradeMapper {

    /** 查询所有分级定义，按等级排序 */
    List<ClassificationGrade> findAll();

    /** 根据分级编码查询 */
    ClassificationGrade findByCode(String gradeCode);

    /** 根据ID查询 */
    ClassificationGrade findById(Long id);

    /** 新增分级定义 */
    int insert(ClassificationGrade grade);

    /** 更新分级定义 */
    int update(ClassificationGrade grade);

    /** 删除分级定义（检查是否有规则引用） */
    int delete(Long id);

    /** 统计使用该分级的规则数量 */
    int countRulesByGrade(String gradeCode);
}
