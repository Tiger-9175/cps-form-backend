package avicit.form.resultshare.service;

import avicit.form.resultshare.common.base.IService;
import avicit.form.resultshare.dto.ResultFieldOptionCreateRequest;
import avicit.form.resultshare.dto.ResultFieldOptionResponse;
import avicit.form.resultshare.dto.ResultFieldOptionUpdateRequest;
import avicit.form.resultshare.entity.ResultFieldOption;

import java.util.List;

/**
 * 字段静态枚举选项服务（{@code OPTIONS_SOURCE=STATIC}）。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public interface IResultFieldOptionService extends IService<ResultFieldOption> {

    /**
     * 查询某字段的启用选项（按 sortNo 升序）。
     *
     * @param fieldDefId 字段定义主键
     * @return 响应列表
     */
    List<ResultFieldOptionResponse> options(Long fieldDefId);

    /**
     * 新增选项。
     *
     * @param request 请求
     * @return 新主键
     */
    Long create(ResultFieldOptionCreateRequest request);

    /**
     * 更新选项（不含 fieldId，不可迁移归属）。
     *
     * @param id      主键
     * @param request 请求
     * @return 是否成功
     */
    boolean update(Long id, ResultFieldOptionUpdateRequest request);

    /**
     * 删除选项。
     *
     * @param id 主键
     * @return 是否成功
     */
    boolean delete(Long id);

    /**
     * 选项值是否重复。
     *
     * @param fieldDefId  字段定义主键
     * @param optionValue 选项值
     * @param excludeId   需排除的主键（编辑场景，可为 null）
     * @return 重复返回 true
     */
    boolean existsValue(Long fieldDefId, String optionValue, Long excludeId);
}
