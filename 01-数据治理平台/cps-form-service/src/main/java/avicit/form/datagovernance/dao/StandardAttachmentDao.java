package avicit.form.datagovernance.dao;


import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 标准文档附件 DAO
 *
 * @author datagovernance Team
 * @since 2026-07-22
 */
@Mapper
public interface StandardAttachmentDao {

    /**
     * 按ID查询
     */
    Map<String, Object> selectById(@Param("id") Long id);

    /**
     * 分页查询（不含BLOB）
     */
    List<Map<String, Object>> selectByPage(@Param("keyword") String keyword,
                                            @Param("parseStatus") String parseStatus,
                                            @Param("offset") int offset,
                                            @Param("limit") int limit);

    /**
     * 统计数量
     */
    int countByPage(@Param("keyword") String keyword,
                    @Param("parseStatus") String parseStatus);

    /**
     * 新增（含BLOB）
     */
    int insert(Map<String, Object> param);

    /**
     * 更新解析状态和结果
     */
    int updateParseResult(@Param("id") Long id,
                           @Param("parseStatus") String parseStatus,
                           @Param("parseResult") String parseResult);

    /**
     * 更新关联的标准条目ID
     */
    int updateItemId(@Param("id") Long id, @Param("itemId") Long itemId);

    /**
     * 获取文件BLOB
     */
    Map<String, Object> selectBlobById(@Param("id") Long id);

    /**
     * 删除
     */
    int delete(@Param("id") Long id);
}
