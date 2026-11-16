package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.LabelDictSecurity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 安全分级字典数据访问接口
 */
@Mapper
public interface LabelDictSecurityDao {

    /** 查询所有启用的安全分级（按 sortOrder 排序） */
    List<LabelDictSecurity> findAllEnabled();

    /** 查询所有安全分级（含禁用） */
    List<LabelDictSecurity> findAll();

    /** 按类型查询（CATEGORY / LEVEL） */
    List<LabelDictSecurity> findByLevelType(@Param("levelType") String levelType);

    /** 按父编码查询级别（parentCode） */
    List<LabelDictSecurity> findByParentCode(@Param("parentCode") String parentCode);

    /** 按 code 查询 */
    LabelDictSecurity findByCode(@Param("code") String code);

    /** 新增 */
    void insert(LabelDictSecurity entity);

    /** 更新 */
    void update(LabelDictSecurity entity);

    /** 删除 */
    void delete(@Param("id") Long id);
}
