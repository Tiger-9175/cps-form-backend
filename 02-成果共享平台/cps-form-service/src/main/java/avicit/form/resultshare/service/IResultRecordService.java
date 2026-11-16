package avicit.form.resultshare.service;

import avicit.form.resultshare.common.PageQuery;
import avicit.form.resultshare.common.PageResult;
import avicit.form.resultshare.common.base.IService;
import avicit.form.resultshare.dto.ResultQueryRequest;
import avicit.form.resultshare.dto.ResultRecordCreateRequest;
import avicit.form.resultshare.dto.ResultRecordResponse;
import avicit.form.resultshare.dto.ResultRecordUpdateRequest;
import avicit.form.resultshare.entity.ResultRecord;

import java.io.OutputStream;
import java.util.Map;

/**
 * 成果记录服务（对应 §7.1 #20–25、#42）。
 *
 * <p>保存时在同一事务内：写主表冗余列 → 写 EAV 值 → 重算 {@code SEARCH_TEXT}/{@code TAGS_TEXT}。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public interface IResultRecordService extends IService<ResultRecord> {

    /**
     * 详情（对应 §7.1 #20）：主表 + 字段定义 + valuesMap + 附件分组。
     *
     * @param id 成果主键
     * @return 详情映射；不存在返回 null
     */
    Map<String, Object> detail(Long id);

    /**
     * 新增成果（对应 §7.1 #21）。
     *
     * @param request 请求
     * @return 新建成果响应
     */
    ResultRecordResponse create(ResultRecordCreateRequest request);

    /**
     * 编辑成果（对应 §7.1 #22）。
     *
     * @param id      主键
     * @param request 请求
     * @return 是否成功
     */
    boolean update(Long id, ResultRecordUpdateRequest request);

    /**
     * 软删除（对应 §7.1 #23，DEL_FLAG=1 进回收站）。
     *
     * @param id 主键
     * @return 是否成功
     */
    boolean softDelete(Long id);

    /**
     * 回收站恢复（对应 §7.1 #24）。
     *
     * @param id 主键
     * @return 是否成功
     */
    boolean restore(Long id);

    /**
     * 变更成果状态（发布 / 下架 / 转草稿）。
     *
     * <p>仅管理员可操作。发布时首次落 {@code PUBLISH_TIME}，转草稿时清空，
     * 下架时保留——保证驾驶舱「本年新增」口径不失真。</p>
     *
     * @param id     成果主键
     * @param status 目标状态：DRAFT / PUBLISHED / UNPUBLISHED
     * @return 是否成功（已是目标状态时视为成功）
     */
    boolean changeStatus(Long id, String status);

    /**
     * 批量变更成果状态（勾选多条 → 批量发布）。
     *
     * <p>逐条走与单条相同的规则；已是目标状态的记录计入成功但不再写库。
     * 全部在同一事务内，任一条不存在则整体回滚。</p>
     *
     * @param ids    成果主键集合（非空，上限 500）
     * @param status 目标状态
     * @return 实际变更条数
     */
    int changeStatusBatch(java.util.List<Long> ids, String status);

    /**
     * 回收站列表（对应 §7.1 #25，DEL_FLAG=1）。
     *
     * @param pageQuery 分页参数
     * @return 分页结果（行结构同列表）
     */
    PageResult<Map<String, Object>> recycle(PageQuery pageQuery);

    /**
     * 导出 xlsx（对应 §7.1 #42；≤1 万行同步）。
     *
     * @param request 查询条件
     * @param out     输出流（调用方负责关闭）
     */
    void export(ResultQueryRequest request, OutputStream out);
}
