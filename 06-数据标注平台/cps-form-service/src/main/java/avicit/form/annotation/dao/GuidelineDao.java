package avicit.form.annotation.dao;

import avicit.form.annotation.entity.AnGuideline;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 标注规范 DAO（XML: dao/GuidelineMapper.xml）。 */
public interface GuidelineDao {

    List<AnGuideline> selectPage(@Param("templateId") Long templateId,
                                 @Param("status") String status,
                                 @Param("keyword") String keyword,
                                 @Param("offset") int offset,
                                 @Param("pageSize") int pageSize);

    long countPage(@Param("templateId") Long templateId,
                   @Param("status") String status,
                   @Param("keyword") String keyword);

    AnGuideline selectById(@Param("id") Long id);

    int countByVersion(@Param("templateId") Long templateId,
                       @Param("version") String version,
                       @Param("excludeId") Long excludeId);

    int insert(AnGuideline guideline);

    int update(AnGuideline guideline);

    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("operator") String operator);
}
