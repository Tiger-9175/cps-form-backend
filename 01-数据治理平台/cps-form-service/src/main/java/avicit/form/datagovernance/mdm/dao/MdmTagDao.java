package avicit.form.datagovernance.mdm.dao;

import avicit.form.datagovernance.mdm.entity.MdmDomainTag;
import avicit.form.datagovernance.mdm.entity.MdmRecordTag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 主数据标签关联 Dao（2026-11-23）。
 *
 * <p>标签字典复用【配置与字典】的 {@code DG_ASSET_TAG}，
 * 本 Dao 只维护「域/记录 ↔ 标签」的关联关系。</p>
 *
 * @author datagovernance Team
 */
@Mapper
public interface MdmTagDao {

    /** 查某主数据域已打的标签（联表带出标签名/颜色） */
    List<MdmDomainTag> findDomainTags(@Param("domainId") Long domainId);

    /** 查某条记录已打的标签 */
    List<MdmRecordTag> findRecordTags(@Param("recordId") Long recordId);

    /** 新增域标签关联 */
    int insertDomainTag(MdmDomainTag rel);

    /** 新增记录标签关联 */
    int insertRecordTag(MdmRecordTag rel);

    /** 取消域上的某个标签 */
    int deleteDomainTag(@Param("domainId") Long domainId, @Param("tagId") Long tagId);

    /** 取消记录上的某个标签 */
    int deleteRecordTag(@Param("recordId") Long recordId, @Param("tagId") Long tagId);

    /** 清空某域的所有标签（域删除时调用） */
    int deleteAllDomainTags(@Param("domainId") Long domainId);

    /** 清空某记录的所有标签 */
    int deleteAllRecordTags(@Param("recordId") Long recordId);

    /** 可打标签字典（读 DG_ASSET_TAG，仅启用的） */
    List<Map<String, Object>> findAvailableTags();

    /** 按标签筛选域 ID 列表（用于目录页筛选） */
    List<Long> findDomainIdsByTag(@Param("tagId") Long tagId);

    /** 按标签筛选记录 ID 列表 */
    List<Long> findRecordIdsByTag(@Param("tagId") Long tagId);
}
