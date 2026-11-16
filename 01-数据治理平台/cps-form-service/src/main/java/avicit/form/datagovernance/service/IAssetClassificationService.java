package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dto.AssetBatchClassifyRequest;
import avicit.form.datagovernance.entity.AssetTag;

import java.util.List;

/**
 * 资产分级打标 Service 接口
 *
 * <p>定义对业务对象的批量分级打标、标签列表查询、标签新增与删除契约。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-31
 */
public interface IAssetClassificationService {

    /**
     * 批量分级打标：对多个业务对象设置资产分级并批量绑定标签
     *
     * @param request 批量分级打标请求 DTO
     * @return 成功处理的业务对象数量
     */
    int batchApply(AssetBatchClassifyRequest request);

    /**
     * 获取标签列表（支持按类型筛选，type 为 null 时返回全部）
     *
     * @param type 标签类型：business/security/domain/custom（可选）
     * @return 标签列表
     */
    List<AssetTag> getTagsByType(String type);

    /**
     * 新增标签
     *
     * @param tag 标签实体
     * @return 新建后的标签（含主键）
     */
    AssetTag addTag(AssetTag tag);

    /**
     * 删除标签
     *
     * @param id 标签ID
     * @return 是否删除成功
     */
    boolean removeTag(Long id);
}
