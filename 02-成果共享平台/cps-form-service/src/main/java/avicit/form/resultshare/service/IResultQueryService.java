package avicit.form.resultshare.service;

import avicit.form.resultshare.common.PageResult;
import avicit.form.resultshare.dto.ResultQueryRequest;
import avicit.form.resultshare.dto.ResultRecordResponse;

import java.util.List;
import java.util.Map;

/**
 * 成果动态查询服务（列表 / 全局检索 / 聚合）。
 *
 * <p>展示层为"行列二维结构"：每行 = 成果冗余列 + {@code valuesMap}（fieldKey → 值）
 * + {@code attachCount}（fieldKey → 附件数），与 02-架构设计 §7.2 的响应结构一致。</p>
 *
 * <h3>安全</h3>
 * <p>所有 {@code fieldKey}/{@code orderBy} 经 {@link ResultQueryFilterGuard} 白名单 +
 * {@link avicit.form.resultshare.common.SqlIdentifierValidator} 校验，条件值一律参数绑定。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public interface IResultQueryService {

    /**
     * 动态分页查询（对应 §7.1 #26）。
     *
     * @param request 查询条件（含 categoryId / keyword / filters / orderBy / 分页）
     * @return 分页结果，元素为"成果冗余列 + valuesMap + attachCount"映射
     */
    PageResult<Map<String, Object>> pageDynamic(ResultQueryRequest request);

    /**
     * 全局检索（对应 §7.1 #27）：跨类、仅已发布，命中六列冗余字段。
     *
     * @param request 查询条件（categoryId 被强制置空）
     * @return 分页结果
     */
    PageResult<Map<String, Object>> search(ResultQueryRequest request);

    /**
     * 聚合列表（对应 §7.1 #28）："全部成果"公共列视图（categoryId 置空）。
     *
     * @param request 查询条件
     * @return 分页结果
     */
    PageResult<Map<String, Object>> aggregate(ResultQueryRequest request);

    /**
     * 取某分类某字段的去重值（对应 §7.1 #29，供筛选下拉）。
     *
     * @param categoryId 分类主键（可为 null）
     * @param fieldKey   字段键（须命中该分类可筛选白名单）
     * @return 去重值列表（每项 {value,label}）
     */
    List<Map<String, Object>> fieldValues(Long categoryId, String fieldKey);

    /**
     * 成果详情（含动态字段值）。内部使用；对外详情见 {@code IResultRecordService#detail}。
     *
     * @param id 成果主键
     * @return 响应；不存在返回 null
     */
    ResultRecordResponse detail(Long id);
}
