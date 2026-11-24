package avicit.form.datagovernance.mdm.service;

import avicit.form.datagovernance.mdm.entity.MdmDomainTag;
import avicit.form.datagovernance.mdm.entity.MdmRecordTag;

import java.util.List;
import java.util.Map;

/**
 * 主数据标签服务（2026-11-23）。
 *
 * <p>标签字典复用【配置与字典】的 {@code DG_ASSET_TAG}，
 * 本服务负责「主数据域 / 主数据记录 ↔ 标签」的打标与取消。</p>
 *
 * @author datagovernance Team
 */
public interface MdmTagService {

    /** 查某主数据域已打的标签 */
    List<MdmDomainTag> getDomainTags(Long domainId);

    /** 查某条记录已打的标签 */
    List<MdmRecordTag> getRecordTags(Long recordId);

    /**
     * 给主数据域打标（全量覆盖语义：先清空再按传入列表重建）。
     *
     * @param domainId 域 ID
     * @param tagIds   标签 ID 列表（空列表表示清空）
     * @param taggedBy 打标人
     * @return 实际建立的关联数
     */
    int tagDomain(Long domainId, List<Long> tagIds, String taggedBy);

    /**
     * 给主数据记录打标（全量覆盖语义）。
     *
     * @param recordId 记录 ID
     * @param tagIds   标签 ID 列表
     * @param taggedBy 打标人
     * @return 实际建立的关联数
     */
    int tagRecord(Long recordId, List<Long> tagIds, String taggedBy);

    /** 取消域上的某个标签 */
    int untagDomain(Long domainId, Long tagId);

    /** 取消记录上的某个标签 */
    int untagRecord(Long recordId, Long tagId);

    /** 可打标签字典（来自 DG_ASSET_TAG） */
    List<Map<String, Object>> getAvailableTags();
}
