package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.AssetOwnership;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 资产权属数据访问接口 (ASSET_OWNERSHIP)
 *
 * <p>记录业务对象的三类权属角色：归属方（HOLDING）、处理方（PROCESSING）、运营方（OPERATING），
 * 每类权属含部门ID/名称与用户ID/名称。支持全量查询、按业务对象查询、登记/更新、分页查询。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Mapper
public interface AssetOwnershipDao {

    /**
     * 查询所有资产权属记录
     * @return 权属列表
     */
    List<AssetOwnership> findAll();

    /**
     * 根据业务对象ID查询权属信息
     * @param businessObjectId 业务对象ID
     * @return 权属信息
     */
    AssetOwnership findByBusinessObjectId(@Param("businessObjectId") Long businessObjectId);

    /**
     * 新增资产权属（登记确权）
     * @param params 参数 map，主键通过 selectKey 回写到 params 的 "id" 键
     */
    void insert(Map<String, Object> params);

    /**
     * 更新资产权属（仅更新非空字段，如权属移交）
     * @param params 参数 map，必须包含 id
     */
    void update(Map<String, Object> params);

    /**
     * 分页查询资产权属
     * @param offset 偏移量（null 时不分页）
     * @param pageSize 每页条数
     * @param condition 条件 map
     * @return 权属分页列表
     */
    List<AssetOwnership> selectPage(@Param("offset") Integer offset,
                                    @Param("pageSize") Integer pageSize,
                                    @Param("condition") Map<String, Object> condition);

    /**
     * 统计符合条件的资产权属总数
     * @param condition 条件 map
     * @return 总记录数
     */
    int selectCount(@Param("condition") Map<String, Object> condition);
}
