package avicit.form.annotation.dao;

import avicit.form.annotation.entity.AnDatasetRelease;
import avicit.form.annotation.entity.AnEvalCase;
import avicit.form.annotation.entity.AnExportJob;
import avicit.form.annotation.entity.AnReleaseItem;
import avicit.form.annotation.dto.ReleaseItemDetail;
import avicit.form.annotation.dto.ReleaseResultDetail;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/** 数据集发布与导出 DAO（XML: dao/ReleaseMapper.xml）。 */
public interface ReleaseDao {

    List<AnDatasetRelease> selectPage(@Param("releaseType") String releaseType,
                                      @Param("status") String status,
                                      @Param("keyword") String keyword,
                                      @Param("offset") int offset,
                                      @Param("pageSize") int pageSize);

    long countPage(@Param("releaseType") String releaseType,
                   @Param("status") String status,
                   @Param("keyword") String keyword);

    AnDatasetRelease selectById(@Param("id") Long id);

    int insert(AnDatasetRelease release);

    /** build 后写入统计、划分、质量报告与 manifest，并置 BUILT */
    int updateBuilt(AnDatasetRelease release);

    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("releasedBy") String releasedBy,
                     @Param("releasedTime") Date releasedTime,
                     @Param("remark") String remark,
                     @Param("operator") String operator);

    int deleteItems(@Param("releaseId") Long releaseId);

    int insertItem(AnReleaseItem item);

    List<AnReleaseItem> selectItems(@Param("releaseId") Long releaseId);

    /** 冻结快照：按 AN_RELEASE_ITEM 取样本，导出不得回查当前数据集 */
    List<ReleaseItemDetail> selectItemDetails(@Param("releaseId") Long releaseId);

    /** KNOWLEDGE 发布：取发布物范围内的 FORM 标注结果，用于生成字段级知识块 */
    List<ReleaseResultDetail> selectFormResults(@Param("releaseId") Long releaseId);

    /** TRAINING 发布：取发布物范围内的 BBOX/SEG 标注结果，用于生成 COCO */
    List<ReleaseResultDetail> selectDrawingResults(@Param("releaseId") Long releaseId);

    /** 关联评测集的用例：用于 QA / SFT 导出 */
    List<AnEvalCase> selectEvalCasesByRelease(@Param("releaseId") Long releaseId);

    AnExportJob selectExportById(@Param("id") Long id);

    int insertExport(AnExportJob job);

    List<AnExportJob> selectExportPage(@Param("releaseId") Long releaseId,
                                       @Param("offset") int offset,
                                       @Param("pageSize") int pageSize);

    long countExportPage(@Param("releaseId") Long releaseId);
}
