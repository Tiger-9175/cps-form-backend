package avicit.form.annotation.dao;

import avicit.form.annotation.entity.AnEvalCase;
import avicit.form.annotation.entity.AnEvalSet;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 评测集与用例 DAO（XML: dao/EvalMapper.xml）。 */
public interface EvalDao {

    List<AnEvalSet> selectPage(@Param("evalType") String evalType,
                               @Param("status") String status,
                               @Param("keyword") String keyword,
                               @Param("offset") int offset,
                               @Param("pageSize") int pageSize);

    long countPage(@Param("evalType") String evalType,
                   @Param("status") String status,
                   @Param("keyword") String keyword);

    AnEvalSet selectById(@Param("id") Long id);

    AnEvalCase selectCaseById(@Param("id") Long id);

    int countByCode(@Param("code") String code);

    int insertSet(AnEvalSet evalSet);

    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("operator") String operator);

    int insertCase(AnEvalCase evalCase);

    List<AnEvalCase> selectCases(@Param("evalSetId") Long evalSetId);

    int countCases(@Param("evalSetId") Long evalSetId);
}
