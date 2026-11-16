package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.DocumentVersion;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 文档版本表数据访问接口
 *
 * @author datagovernance Team
 */
@Mapper
public interface DocumentVersionDao {

    @Insert("INSERT INTO DG_DOCUMENT_VERSION (ID, DOCUMENT_ID, VERSION_NO, FILE_PATH, FILE_SIZE, FILE_HASH, "
            + "CHANGE_NOTE, CREATE_TIME, CREATE_BY) "
            + "VALUES (#{id, jdbcType=NUMERIC}, #{documentId, jdbcType=NUMERIC}, #{versionNo, jdbcType=NUMERIC}, "
            + "#{filePath, jdbcType=VARCHAR}, #{fileSize, jdbcType=NUMERIC}, #{fileHash, jdbcType=VARCHAR}, "
            + "#{changeNote, jdbcType=VARCHAR}, TO_DATE(#{createTime, jdbcType=VARCHAR}, 'YYYY-MM-DD HH24:MI:SS'), #{createBy, jdbcType=VARCHAR})")
    @Options(useGeneratedKeys = false)
    void insert(DocumentVersion entity);

    @Select("SELECT * FROM DG_DOCUMENT_VERSION WHERE DOCUMENT_ID = #{documentId} ORDER BY VERSION_NO DESC")
    List<DocumentVersion> selectByDocumentId(@Param("documentId") Long documentId);

    @Select("SELECT NVL(MAX(VERSION_NO), 0) FROM DG_DOCUMENT_VERSION WHERE DOCUMENT_ID = #{documentId}")
    int getMaxVersionNo(@Param("documentId") Long documentId);
}
