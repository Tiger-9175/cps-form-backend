package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.Document;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

/**
 * 文档主表数据访问接口
 *
 * @author datagovernance Team
 */
@Mapper
public interface DocumentDao {

    @Select("<script>"
            + "SELECT * FROM ("
            + "  SELECT d.*, ROWNUM rn FROM ("
            + "    SELECT * FROM DG_DOCUMENT WHERE STATUS = 'ACTIVE'"
            + "    <if test='keyword != null and keyword != \"\"'>"
            + "      AND (DOC_NAME LIKE '%' || #{keyword} || '%' OR DESCRIPTION LIKE '%' || #{keyword} || '%')"
            + "    </if>"
            + "    <if test='docType != null and docType != \"\"'>"
            + "      AND DOC_TYPE = #{docType}"
            + "    </if>"
            + "    <if test='category != null and category != \"\"'>"
            + "      AND CATEGORY = #{category}"
            + "    </if>"
            + "    <if test='status != null and status != \"\"'>"
            + "      AND STATUS = #{status}"
            + "    </if>"
            + "    ORDER BY CREATE_TIME DESC"
            + "  ) d WHERE ROWNUM &lt;= #{offset} + #{limit}"
            + ") WHERE rn &gt; #{offset}"
            + "</script>")
    List<Document> selectList(@Param("keyword") String keyword,
                              @Param("docType") String docType,
                              @Param("category") String category,
                              @Param("status") String status,
                              @Param("offset") int offset,
                              @Param("limit") int limit);

    @Select("<script>"
            + "SELECT COUNT(*) FROM DG_DOCUMENT WHERE STATUS = 'ACTIVE'"
            + "<if test='keyword != null and keyword != \"\"'>"
            + "  AND (DOC_NAME LIKE '%' || #{keyword} || '%' OR DESCRIPTION LIKE '%' || #{keyword} || '%')"
            + "</if>"
            + "<if test='docType != null and docType != \"\"'>"
            + "  AND DOC_TYPE = #{docType}"
            + "</if>"
            + "<if test='category != null and category != \"\"'>"
            + "  AND CATEGORY = #{category}"
            + "</if>"
            + "<if test='status != null and status != \"\"'>"
            + "  AND STATUS = #{status}"
            + "</if>"
            + "</script>")
    int count(@Param("keyword") String keyword,
              @Param("docType") String docType,
              @Param("category") String category,
              @Param("status") String status);

    @Select("SELECT * FROM DG_DOCUMENT WHERE ID = #{id}")
    Document selectById(@Param("id") Long id);

    @Insert("INSERT INTO DG_DOCUMENT (ID, DOC_NAME, DOC_TYPE, FILE_PATH, FILE_SIZE, FILE_HASH, "
            + "DOMAIN_ID, CATEGORY, DESCRIPTION, RELATED_TABLE, STATUS, CURRENT_VERSION, "
            + "CREATE_TIME, CREATE_BY) "
            + "VALUES (#{id, jdbcType=NUMERIC}, #{docName, jdbcType=VARCHAR}, #{docType, jdbcType=VARCHAR}, "
            + "#{filePath, jdbcType=VARCHAR}, #{fileSize, jdbcType=NUMERIC}, #{fileHash, jdbcType=VARCHAR}, "
            + "#{domainId, jdbcType=NUMERIC}, #{category, jdbcType=VARCHAR}, #{description, jdbcType=VARCHAR}, "
            + "#{relatedTable, jdbcType=VARCHAR}, #{status, jdbcType=VARCHAR}, #{currentVersion, jdbcType=NUMERIC}, "
            + "TO_DATE(#{createTime, jdbcType=VARCHAR}, 'YYYY-MM-DD HH24:MI:SS'), #{createBy, jdbcType=VARCHAR})")
    @Options(useGeneratedKeys = false)
    void insert(Document entity);

    @Update("UPDATE DG_DOCUMENT SET DOC_NAME = #{docName, jdbcType=VARCHAR}, DOC_TYPE = #{docType, jdbcType=VARCHAR}, "
            + "FILE_PATH = #{filePath, jdbcType=VARCHAR}, FILE_SIZE = #{fileSize, jdbcType=NUMERIC}, FILE_HASH = #{fileHash, jdbcType=VARCHAR}, "
            + "DOMAIN_ID = #{domainId, jdbcType=NUMERIC}, CATEGORY = #{category, jdbcType=VARCHAR}, DESCRIPTION = #{description, jdbcType=VARCHAR}, "
            + "RELATED_TABLE = #{relatedTable, jdbcType=VARCHAR}, STATUS = #{status, jdbcType=VARCHAR}, "
            + "CURRENT_VERSION = #{currentVersion, jdbcType=NUMERIC}, UPDATE_TIME = TO_DATE(#{updateTime, jdbcType=VARCHAR}, 'YYYY-MM-DD HH24:MI:SS'), UPDATE_BY = #{updateBy, jdbcType=VARCHAR} "
            + "WHERE ID = #{id, jdbcType=NUMERIC}")
    void update(Document entity);

    @Update("UPDATE DG_DOCUMENT SET STATUS = 'INACTIVE', UPDATE_TIME = TO_DATE(#{updateTime, jdbcType=VARCHAR}, 'YYYY-MM-DD HH24:MI:SS'), UPDATE_BY = #{updateBy, jdbcType=VARCHAR} "
            + "WHERE ID = #{id, jdbcType=NUMERIC}")
    void deleteById(@Param("id") Long id,
                    @Param("updateTime") String updateTime,
                    @Param("updateBy") String updateBy);
}
