package avicit.form.annotation.dao;

import avicit.form.annotation.entity.AnEvalResult;
import avicit.form.annotation.entity.AnEvalRun;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 评测运行 DAO（XML: dao/EvalRunMapper.xml）。 */
public interface EvalRunDao {

    int insertRun(AnEvalRun run);

    int updateSummary(AnEvalRun run);

    int insertResult(AnEvalResult result);

    AnEvalRun selectById(@Param("id") Long id);

    List<AnEvalRun> selectRuns(@Param("evalSetId") Long evalSetId);

    List<AnEvalResult> selectResults(@Param("runId") Long runId);

    int deleteResults(@Param("runId") Long runId);

    int deleteRun(@Param("id") Long id);
}
