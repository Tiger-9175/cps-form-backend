package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.SysUser;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 系统用户 DAO
 *
 * @author datagovernance Team
 * @since 2026-07-23
 */
@Repository
public interface SysUserDao {

    SysUser findById(@Param("id") Long id);

    SysUser findByCode(@Param("userCode") String userCode);

    List<SysUser> findByOrgId(@Param("orgId") Long orgId);

    List<SysUser> findAll(@Param("status") String status);

    int insert(SysUser user);

    int update(SysUser user);

    int deleteById(@Param("id") Long id);

    int countByOrgId(@Param("orgId") Long orgId);
}
