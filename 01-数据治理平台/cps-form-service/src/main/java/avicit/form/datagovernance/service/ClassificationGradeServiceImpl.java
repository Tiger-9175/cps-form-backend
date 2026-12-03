package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.ClassificationGradeDao;
import avicit.form.datagovernance.entity.ClassificationGrade;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 分类分级 Service 实现。
 *
 * <p>V5.5 双 DAO 合并：ClassificationGradeDao 已继承 ClassificationGradeMapper，
 * 仅通过 baseMapper（类型为 ClassificationGradeDao）即可同时获得通用 CRUD 与自定义业务查询，
 * 无需单独注入 Dao 字段。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Service
@DS("lcqd")
public class ClassificationGradeServiceImpl
        extends BaseServiceImpl<ClassificationGradeDao, ClassificationGrade>
        implements IClassificationGradeService {

    /** 查询所有分级定义 */
    @Override
    public List<ClassificationGrade> findAll() {
        return baseMapper.findAll();
    }

    /** 根据分级编码查询 */
    @Override
    public ClassificationGrade findByCode(String gradeCode) {
        return baseMapper.findByCode(gradeCode);
    }

    /** 根据ID查询 */
    @Override
    public ClassificationGrade findById(Long id) {
        return baseMapper.findById(id);
    }

    /** 新增分级定义 */
    @Override
    public void insert(ClassificationGrade grade) {
        baseMapper.insert(grade);
    }

    /** 更新分级定义 */
    @Override
    public void update(ClassificationGrade grade) {
        baseMapper.update(grade);
    }

    /** 删除分级定义（含引用检查） */
    @Override
    public boolean delete(Long id) {
        ClassificationGrade grade = baseMapper.findById(id);
        if (grade == null) {
            return false;
        }
        int refCount = baseMapper.countRulesByGrade(grade.getGradeCode());
        if (refCount > 0) {
            throw new DataGovernanceException("分级 " + grade.getGradeName() + " 被 " + refCount + " 条规则引用，无法删除");
        }
        baseMapper.delete(id);
        return true;
    }
}
