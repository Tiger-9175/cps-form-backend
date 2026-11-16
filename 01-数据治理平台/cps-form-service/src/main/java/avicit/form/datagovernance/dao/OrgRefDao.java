package avicit.form.datagovernance.dao;


import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

/**
 * 组织架构引用 DAO（只读 V_HR_ORG_REF）
 * <p>
 * 数据由DBA通过JOB从HR系统同步，应用层只读。
 * </p>
 */
@Mapper
public interface OrgRefDao {

    /** 获取所有有效组织列表 */
    List<Map<String, Object>> findAllActive();

    /** 根据组织编码查询 */
    Map<String, Object> findByOrgCode(String orgCode);

    /** 查询指定组织下的子组织（递归） */
    List<Map<String, Object>> findChildren(String parentOrgCode);

    /** 查询指定层级的所有组织 */
    List<Map<String, Object>> findByLevel(String orgType);
}
