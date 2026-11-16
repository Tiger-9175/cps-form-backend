package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.DataStandardCatalog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 数据标准目录 DAO
 *
 * @author datagovernance Team
 * @since 2026-07-22
 */
@Mapper
public interface DataStandardCatalogDao extends DataStandardCatalogMapper {

    /**
     * 查询全部目录
     */
    List<DataStandardCatalog> selectAll();

    /**
     * 按父目录ID查询子目录
     */
    List<DataStandardCatalog> selectByParentId(@Param("parentId") Long parentId);

    /**
     * 按业务域ID查询
     */
    List<DataStandardCatalog> selectByDomainId(@Param("domainId") Long domainId);

    /**
     * 按ID查询
     */
    DataStandardCatalog selectById(@Param("id") Long id);

    /**
     * 按编码查询
     */
    DataStandardCatalog selectByCode(@Param("catalogCode") String catalogCode);

    /**
     * 分页查询
     */
    List<DataStandardCatalog> selectByPage(@Param("keyword") String keyword);

    /**
     * 统计数量
     */
    int countByPage(@Param("keyword") String keyword);

    /**
     * 新增
     */
    int insert(DataStandardCatalog entity);

    /**
     * 更新
     */
    int update(DataStandardCatalog entity);

    /**
     * 删除
     */
    int delete(@Param("id") Long id);

    /**
     * 检查是否存在子目录
     */
    int countChildren(@Param("parentId") Long parentId);
}
