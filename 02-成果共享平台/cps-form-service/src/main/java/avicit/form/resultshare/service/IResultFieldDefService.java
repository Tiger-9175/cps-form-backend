package avicit.form.resultshare.service;

import avicit.form.resultshare.common.base.IService;
import avicit.form.resultshare.dto.ResultFieldDefCreateRequest;
import avicit.form.resultshare.dto.ResultFieldDefResponse;
import avicit.form.resultshare.dto.ResultFieldDefUpdateRequest;
import avicit.form.resultshare.entity.ResultFieldDef;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 字段定义（EAV 元数据）服务。
 *
 * <p>{@code fieldKey} 由系统生成（{@code field_%04d}）且创建后永不可改（墓碑机制基石）。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public interface IResultFieldDefService extends IService<ResultFieldDef> {

    /**
     * 按分类查询字段定义（含停用，按 sortNo 升序）。
     *
     * @param categoryId 分类主键
     * @return 响应列表
     */
    List<ResultFieldDefResponse> listByCategory(Long categoryId);

    /**
     * 详情。
     *
     * @param id 主键
     * @return 响应；不存在返回 null
     */
    ResultFieldDefResponse detail(Long id);

    /**
     * 新增字段定义（自动生成 fieldKey）。
     *
     * @param request 请求
     * @return 新主键
     */
    Long create(ResultFieldDefCreateRequest request);

    /**
     * 更新字段定义（fieldKey 不可改，仅用于变更检测）。
     *
     * @param id      主键
     * @param request 请求
     * @return 是否成功
     */
    boolean update(Long id, ResultFieldDefUpdateRequest request);

    /**
     * 删除字段定义（系统字段禁止；已有值的字段禁止删除，建议停用）。
     *
     * @param id 主键
     * @return 是否成功
     */
    boolean delete(Long id);

    /**
     * 该分类（或全部分类，categoryId 为 null 时）可筛选且启用的字段键集合。
     *
     * @param categoryId 分类主键，可为 null
     * @return 字段键集合
     */
    Set<String> filterableKeys(Long categoryId);

    /**
     * 该分类（或全部分类）可检索且启用的字段键集合。
     *
     * @param categoryId 分类主键，可为 null
     * @return 字段键集合
     */
    Set<String> searchableKeys(Long categoryId);

    /**
     * 该分类下启用字段（按 sortNo 升序）。
     *
     * @param categoryId 分类主键
     * @return 实体列表
     */
    List<ResultFieldDef> listEnabledByCategory(Long categoryId);

    /**
     * 该分类下启用字段的 fieldKey -> 定义 映射。
     *
     * @param categoryId 分类主键
     * @return 映射
     */
    Map<String, ResultFieldDef> keyMapByCategory(Long categoryId);

    /**
     * 上架 / 停用字段（对应 §7.1 #12，墓碑：停用不删值）。
     *
     * @param id     主键
     * @param status ENABLED / DISABLED
     * @return 是否成功
     */
    boolean updateStatus(Long id, String status);

    /**
     * 批量排序（对应 §7.1 #13）：按 ids 顺序重排 sortNo。
     *
     * @param ids 目标顺序主键列表
     * @return 受影响条数
     */
    int sort(java.util.List<Long> ids);

    /**
     * 从来源分类继承字段（对应 §7.1 #14，复制并重新生成 fieldKey）。
     *
     * @param categoryId     目标分类
     * @param fromCategoryId 来源分类
     * @return 复制的字段数
     */
    int inherit(Long categoryId, Long fromCategoryId);

    /**
     * 改字段类型（对应 §7.1 #15，三步走）。
     *
     * @param id        主键
     * @param fieldType 目标类型码
     * @param confirm   false = 仅预检返回影响量；true = 真正落库
     * @return 预检/执行结果（含受影响值行数等）
     */
    Map<String, Object> changeType(Long id, String fieldType, boolean confirm);
}
