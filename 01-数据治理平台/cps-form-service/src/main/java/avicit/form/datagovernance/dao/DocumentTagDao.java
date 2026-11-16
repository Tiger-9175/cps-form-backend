package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.DocumentTag;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 文档标签关联表数据访问接口
 *
 * @author datagovernance Team
 */
@Mapper
public interface DocumentTagDao {

    @Insert("INSERT INTO DG_DOCUMENT_TAG (ID, DOCUMENT_ID, TAG_TYPE, TAG_CODE, TAG_VALUE) "
            + "VALUES (#{id}, #{documentId}, #{tagType}, #{tagCode}, #{tagValue})")
    @Options(useGeneratedKeys = false)
    void insert(DocumentTag entity);

    @Delete("DELETE FROM DG_DOCUMENT_TAG WHERE DOCUMENT_ID = #{documentId}")
    void deleteByDocumentId(@Param("documentId") Long documentId);

    @Select("SELECT * FROM DG_DOCUMENT_TAG WHERE DOCUMENT_ID = #{documentId}")
    List<DocumentTag> selectByDocumentId(@Param("documentId") Long documentId);
}
