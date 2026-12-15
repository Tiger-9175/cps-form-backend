package avicit.form.dataproduct.spec.dao;

import avicit.form.dataproduct.spec.domain.DpGuideline;
import avicit.form.dataproduct.spec.domain.DpLabel;
import avicit.form.dataproduct.spec.domain.DpLabelSet;
import avicit.form.dataproduct.spec.domain.DpTemplate;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 模板 / 标签集 / 规范 DAO（XML: spec/dao/DpSpecMapper.xml）。 */
public interface DpSpecDao {

    List<DpLabelSet> selectLabelSetPage(@Param("keyword") String keyword,
                                        @Param("dataType") String dataType,
                                        @Param("status") String status,
                                        @Param("offset") int offset,
                                        @Param("pageSize") int pageSize);

    long countLabelSet(@Param("keyword") String keyword,
                       @Param("dataType") String dataType,
                       @Param("status") String status);

    DpLabelSet selectLabelSetById(@Param("id") Long id);

    int countLabelSetCode(@Param("code") String code, @Param("excludeId") Long excludeId);

    int insertLabelSet(DpLabelSet labelSet);

    int updateLabelSet(DpLabelSet labelSet);

    int updateLabelSetStatus(@Param("id") Long id, @Param("status") String status);

    List<DpLabel> selectLabels(@Param("labelSetId") Long labelSetId);

    DpLabel selectLabelById(@Param("id") Long id);

    int countLabelKey(@Param("labelSetId") Long labelSetId,
                      @Param("labelKey") String labelKey,
                      @Param("excludeId") Long excludeId);

    int insertLabel(DpLabel label);

    int updateLabel(DpLabel label);

    int deleteLabel(@Param("id") Long id);

    List<DpTemplate> selectTemplatePage(@Param("keyword") String keyword,
                                        @Param("dataType") String dataType,
                                        @Param("taskType") String taskType,
                                        @Param("status") String status,
                                        @Param("offset") int offset,
                                        @Param("pageSize") int pageSize);

    long countTemplate(@Param("keyword") String keyword,
                       @Param("dataType") String dataType,
                       @Param("taskType") String taskType,
                       @Param("status") String status);

    DpTemplate selectTemplateById(@Param("id") Long id);

    int countTemplateCode(@Param("code") String code, @Param("excludeId") Long excludeId);

    int insertTemplate(DpTemplate template);

    int updateTemplate(DpTemplate template);

    int updateTemplateStatus(@Param("id") Long id,
                             @Param("status") String status,
                             @Param("operator") String operator);

    List<DpGuideline> selectGuidelines(@Param("templateId") Long templateId);

    DpGuideline selectGuidelineById(@Param("id") Long id);

    int countGuidelineVersion(@Param("templateId") Long templateId,
                              @Param("versionNo") String versionNo,
                              @Param("excludeId") Long excludeId);

    int insertGuideline(DpGuideline guideline);

    int updateGuideline(DpGuideline guideline);

    int updateGuidelineStatus(@Param("id") Long id, @Param("status") String status);
}
