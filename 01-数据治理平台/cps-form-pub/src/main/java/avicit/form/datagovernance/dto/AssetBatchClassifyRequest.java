package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;

import java.util.List;

/**
 * 资产批量分级打标请求 DTO
 *
 * <p>一次性对多个业务对象设置资产分级并批量打标。
 * 必填：businessObjectIds（非空）、assetLevel（非空）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class AssetBatchClassifyRequest {

    /** 待分级打标的业务对象ID列表（必填，不可为空） */
    @NotEmpty(message = "业务对象ID列表不能为空")
    private List<Long> businessObjectIds;

    /** 目标资产分级：core-核心 / important-重要 / normal-普通（必填） */
    @NotBlank(message = "资产分级不能为空")
    private String assetLevel;

    /** 待批量绑定的标签ID列表（可选，为空则仅分级不打标） */
    private List<Long> tagIds;

    public List<Long> getBusinessObjectIds() { return businessObjectIds; }
    public void setBusinessObjectIds(List<Long> businessObjectIds) { this.businessObjectIds = businessObjectIds; }

    public String getAssetLevel() { return assetLevel; }
    public void setAssetLevel(String assetLevel) { this.assetLevel = assetLevel; }

    public List<Long> getTagIds() { return tagIds; }
    public void setTagIds(List<Long> tagIds) { this.tagIds = tagIds; }
}
