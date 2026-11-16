package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;

/**
 * 收藏查询备注名称更新 - 请求 DTO
 *
 * <p>用于 PUT /api/form/nl2sql/favorites/{id} 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class Nl2sqlFavoriteNameUpdateRequest {

    /** 收藏备注名称，必填 */
    @NotBlank
    private String favoriteName;

    public String getFavoriteName() { return favoriteName; }
    public void setFavoriteName(String favoriteName) { this.favoriteName = favoriteName; }
}
