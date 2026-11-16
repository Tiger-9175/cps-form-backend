package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.BusinessDomain;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 业务域数据访问接口
 * 用于管理数据治理中的业务域分类信息，支持树形结构
 */
@Mapper
public interface BusinessDomainDao extends BusinessDomainMapper {

    /**
     * 查询所有业务域
     * @return 业务域列表
     */
    List<BusinessDomain> findAll();

    /**
     * 根据ID查询业务域
     * @param id 业务域ID
     * @return 业务域信息
     */
    BusinessDomain findById(@Param("id") Long id);

    /**
     * 根据父级ID查询子业务域列表
     * @param parentId 父级业务域ID
     * @return 子业务域列表
     */
    List<BusinessDomain> findByParentId(@Param("parentId") Long parentId);

    /**
     * 新增业务域
     * @param params 业务域参数 map
     */
    void insert(Map<String, Object> params);

    /**
     * 更新业务域
     * @param params 业务域参数 map
     */
    void update(Map<String, Object> params);

    /**
     * 删除业务域
     * @param id 业务域ID
     */
    void delete(@Param("id") Long id);

    /**
     * 查询业务域树形结构（扁平列表，Java 层构建树）
     * @return 业务域树列表
     */
    List<BusinessDomain> findTree();
}
