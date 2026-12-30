package avicit.form.dataproduct.release.dao;

import avicit.form.dataproduct.release.domain.DpEvalCase;
import avicit.form.dataproduct.release.domain.DpEvalSet;
import avicit.form.dataproduct.release.domain.DpExportJob;
import avicit.form.dataproduct.release.domain.DpKbChunk;
import avicit.form.dataproduct.release.domain.DpKbPackage;
import avicit.form.dataproduct.release.domain.DpRelease;
import avicit.form.dataproduct.release.domain.DpReleaseItem;
import avicit.form.dataproduct.release.domain.DpTrainingPackage;
import avicit.form.dataproduct.release.dto.DpReleaseItemView;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 发布物 / 导出 / 评测集 / 知识包 / 训练包 DAO（XML: release/dao/DpReleaseMapper.xml）。 */
public interface DpReleaseDao {

    List<DpRelease> selectReleasePage(@Param("keyword") String keyword,
                                      @Param("releaseType") String releaseType,
                                      @Param("status") String status,
                                      @Param("offset") int offset,
                                      @Param("pageSize") int pageSize);

    long countRelease(@Param("keyword") String keyword,
                      @Param("releaseType") String releaseType,
                      @Param("status") String status);

    DpRelease selectReleaseById(@Param("id") Long id);

    int countReleaseCode(@Param("code") String code);

    int insertRelease(DpRelease release);

    int updateReleaseBuild(@Param("id") Long id,
                           @Param("itemCount") long itemCount,
                           @Param("contentHash") String contentHash,
                           @Param("manifestJson") String manifestJson);

    int publishRelease(@Param("id") Long id, @Param("operator") String operator);

    int deprecateRelease(@Param("id") Long id, @Param("operator") String operator);

    int insertReleaseItem(DpReleaseItem item);

    List<DpReleaseItemView> selectReleaseItemsPage(@Param("releaseId") Long releaseId,
                                                   @Param("split") String split,
                                                   @Param("offset") int offset,
                                                   @Param("pageSize") int pageSize);

    long countReleaseItems(@Param("releaseId") Long releaseId, @Param("split") String split);

    List<DpReleaseItemView> selectReleaseItemsAll(@Param("releaseId") Long releaseId);

    int insertExportJob(DpExportJob job);

    List<DpExportJob> selectExportJobs(@Param("releaseId") Long releaseId);

    List<DpEvalSet> selectEvalSetPage(@Param("keyword") String keyword,
                                      @Param("evalType") String evalType,
                                      @Param("status") String status,
                                      @Param("offset") int offset,
                                      @Param("pageSize") int pageSize);

    long countEvalSet(@Param("keyword") String keyword,
                      @Param("evalType") String evalType,
                      @Param("status") String status);

    DpEvalSet selectEvalSetById(@Param("id") Long id);

    int countEvalCode(@Param("code") String code);

    int insertEvalSet(DpEvalSet evalSet);

    int updateEvalSetStatus(@Param("id") Long id, @Param("status") String status);

    List<DpEvalCase> selectEvalCases(@Param("evalSetId") Long evalSetId);

    long countEvalCases(@Param("evalSetId") Long evalSetId);

    int insertEvalCase(DpEvalCase evalCase);

    List<DpKbPackage> selectKbPackagePage(@Param("keyword") String keyword,
                                          @Param("offset") int offset,
                                          @Param("pageSize") int pageSize);

    long countKbPackage(@Param("keyword") String keyword);

    DpKbPackage selectKbPackageById(@Param("id") Long id);

    int countKbCode(@Param("code") String code);

    int insertKbPackage(DpKbPackage pkg);

    int updateKbPackageBuild(@Param("id") Long id,
                             @Param("chunkCount") Long chunkCount,
                             @Param("manifestJson") String manifestJson,
                             @Param("status") String status);

    int deleteKbChunks(@Param("packageId") Long packageId);

    int insertKbChunk(DpKbChunk chunk);

    List<DpKbChunk> selectKbChunks(@Param("packageId") Long packageId);

    long countKbChunks(@Param("packageId") Long packageId);

    List<DpTrainingPackage> selectTrainingPackagePage(@Param("keyword") String keyword,
                                                      @Param("offset") int offset,
                                                      @Param("pageSize") int pageSize);

    long countTrainingPackage(@Param("keyword") String keyword);

    DpTrainingPackage selectTrainingPackageById(@Param("id") Long id);

    int countTrainingCode(@Param("code") String code);

    int insertTrainingPackage(DpTrainingPackage pkg);

    int updateTrainingPackageBuild(@Param("id") Long id,
                                   @Param("sampleCount") Long sampleCount,
                                   @Param("tokenEstimate") Long tokenEstimate,
                                   @Param("filePath") String filePath,
                                   @Param("checksum") String checksum,
                                   @Param("status") String status);

    List<avicit.form.dataproduct.release.domain.DpEvalTarget> selectEvalTargets();

    avicit.form.dataproduct.release.domain.DpEvalTarget selectEvalTargetById(@Param("id") Long id);

    int countEvalTargetCode(@Param("code") String code);

    int insertEvalTarget(avicit.form.dataproduct.release.domain.DpEvalTarget target);

    int countEvalRunCode(@Param("code") String code);

    int insertEvalRun(avicit.form.dataproduct.release.domain.DpEvalRun run);

    int updateEvalRun(avicit.form.dataproduct.release.domain.DpEvalRun run);

    avicit.form.dataproduct.release.domain.DpEvalRun selectEvalRunById(@Param("id") Long id);

    List<avicit.form.dataproduct.release.domain.DpEvalRun> selectEvalRuns(@Param("evalSetId") Long evalSetId);

    int insertEvalResult(@Param("runId") Long runId,
                         @Param("evalSetId") Long evalSetId,
                         @Param("caseId") Long caseId,
                         @Param("passed") String passed,
                         @Param("score") java.math.BigDecimal score,
                         @Param("prediction") String prediction,
                         @Param("detailJson") String detailJson);

    List<Map<String, Object>> selectEvalResults(@Param("runId") Long runId);

    int insertKbSync(@Param("packageId") Long packageId,
                     @Param("targetType") String targetType,
                     @Param("targetRef") String targetRef,
                     @Param("status") String status,
                     @Param("message") String message);

    List<Map<String, Object>> selectKbSyncs(@Param("packageId") Long packageId);

    int updateKbPackageStatus(@Param("id") Long id, @Param("status") String status);
}
