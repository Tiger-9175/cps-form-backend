package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.TableFavorite;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 用户表收藏数据访问接口
 * 管理用户对数据表的收藏操作：增删查
 */
@Mapper
public interface TableFavoriteDao {

    /**
     * 根据用户名和表名查询收藏记录
     */
    TableFavorite findByUserAndTable(@Param("userName") String userName, @Param("tableName") String tableName);

    /**
     * 查询用户的所有收藏列表（含表元数据信息）
     */
    List<Map<String, Object>> findFavoritesByUser(@Param("userName") String userName);

    /**
     * 新增收藏
     */
    void insert(Map<String, Object> params);

    /**
     * 取消收藏
     */
    void deleteByUserAndTable(@Param("userName") String userName, @Param("tableName") String tableName);

    /**
     * 检查是否已收藏
     */
    int existsByUserAndTable(@Param("userName") String userName, @Param("tableName") String tableName);

    /**
     * 查询某表被收藏的总次数
     */
    int countByTableName(@Param("tableName") String tableName);
}
