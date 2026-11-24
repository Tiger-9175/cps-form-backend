package avicit.form.datagovernance.mdm.service;

import avicit.form.datagovernance.mdm.entity.MdmDomain;
import avicit.form.datagovernance.mdm.entity.MdmAttributeDef;
import avicit.form.datagovernance.mdm.entity.MdmCodeRule;

import java.util.List;
import java.util.Map;

/**
 * MDM 主数据域 Service 接口。
 * <p>
 * 负责主数据域（Domain）及其下属属性定义、编码规则的 CRUD 管理，
 * 以及编码生成、编码预览等核心业务操作。
 * </p>
 *
 * @author OracleTrac Team
 * @since V4.0.0
 */
public interface MdmDomainService {

    /**
     * 根据关键词查询主数据域列表。
     */
    List<MdmDomain> listDomains(String keyword);

    /**
     * 根据ID获取主数据域。
     */
    MdmDomain getDomainById(Long id);

    /**
     * 根据域编码获取主数据域。
     */
    MdmDomain getDomainByCode(String domainCode);

    /**
     * 创建主数据域。
     */
    MdmDomain createDomain(MdmDomain domain);

    /**
     * 更新主数据域。
     */
    MdmDomain updateDomain(MdmDomain domain);

    /**
     * 删除主数据域。
     */
    void deleteDomain(Long id);

    /**
     * 根据域ID获取属性定义列表。
     */
    List<MdmAttributeDef> getAttributesByDomainId(Long domainId);

    /**
     * 创建属性定义。
     */
    MdmAttributeDef createAttribute(MdmAttributeDef attr);

    /**
     * 更新属性定义。
     */
    MdmAttributeDef updateAttribute(MdmAttributeDef attr);

    /**
     * 删除属性定义。
     */
    void deleteAttribute(Long id);

    /**
     * 根据关联元数据表自动导入字段到属性定义（按属性编码去重，已存在则跳过）。
     *
     * @param domainId    主数据域ID（需先创建域）
     * @param metaTableId 关联元数据表ID（可为 null，null 时不执行）
     * @return 本次实际新增的属性数量
     */
    int importAttributesFromMetaTable(Long domainId, Long metaTableId);

    /**
     * 更新属性排序。
     */
    void updateAttributeSort(Long id, Integer sortOrder);

    /**
     * 根据域ID获取编码规则。
     */
    MdmCodeRule getCodeRuleByDomainId(Long domainId);

    /**
     * 保存编码规则（按域ID upsert）。
     */
    MdmCodeRule saveCodeRule(MdmCodeRule rule);

    /**
     * 按ID更新编码规则。
     */
    MdmCodeRule updateCodeRule(MdmCodeRule rule);

    /**
     * 预览编码规则生成结果。
     *
     * @param params 编码规则参数（rulePattern、prefix、domainCode、seqLength、currentSeq、includeDomain、includeDate、dateFormat、randomLength）
     * @return 编码预览字符串
     */
    String previewCode(Map<String, Object> params);

    /**
     * 生成下一个编码值（自增）。
     *
     * <p>仅返回流水号数字，不含前缀/日期。用于兼容旧调用方；
     * 需要完整编码（如 MAT-20261123-0001）请用 {@link #generateCode(Long)}。</p>
     */
    long generateNextCode(Long domainId);

    /**
     * 生成完整编码（按规则的 rulePattern 拼装）。
     *
     * <p>2026-11-23 新增：原实现只返回流水号 `1/2/3`，配置的 PREFIX / DATE_FORMAT
     * 全部未生效。本方法在自增流水号的基础上复用 {@link #previewCode(Map)} 的
     * 占位符替换逻辑，保证「预览」与「实际生成」口径完全一致。</p>
     *
     * @param domainId 主数据域 ID
     * @return 完整编码字符串，如 MAT-20261123-0001
     */
    String generateCode(Long domainId);
}
