package avicit.form.annotation.dao;

import avicit.form.annotation.entity.AnTemplate;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 标注模板 DAO（XML: dao/TemplateMapper.xml）。 */
public interface TemplateDao {

    List<AnTemplate> selectPage(@Param("keyword") String keyword,
                                @Param("dataType") String dataType,
                                @Param("status") String status,
                                @Param("offset") int offset,
                                @Param("pageSize") int pageSize);

    long selectCount(@Param("keyword") String keyword,
                     @Param("dataType") String dataType,
                     @Param("status") String status);

    List<AnTemplate> selectList(@Param("dataType") String dataType,
                                @Param("onlyPublished") boolean onlyPublished);

    AnTemplate selectById(@Param("id") Long id);

    int insert(AnTemplate template);

    int update(AnTemplate template);

    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("updateBy") String updateBy);

    int updateUseCount(@Param("id") Long id, @Param("delta") int delta);

    int deleteById(@Param("id") Long id);

    int countByCode(@Param("code") String code, @Param("excludeId") Long excludeId);

    int countTaskRefs(@Param("templateId") Long templateId);
}
