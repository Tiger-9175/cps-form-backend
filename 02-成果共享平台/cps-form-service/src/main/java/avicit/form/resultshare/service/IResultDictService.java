package avicit.form.resultshare.service;

import avicit.form.resultshare.common.base.IService;
import avicit.form.resultshare.dto.ResultDictCreateRequest;
import avicit.form.resultshare.dto.ResultDictItemCreateRequest;
import avicit.form.resultshare.dto.ResultDictItemResponse;
import avicit.form.resultshare.dto.ResultDictResponse;
import avicit.form.resultshare.dto.ResultDictUpdateRequest;
import avicit.form.resultshare.entity.ResultDict;

import java.util.List;

/**
 * 字典服务（{@code OPTIONS_SOURCE=DICT} 的选项来源）。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public interface IResultDictService extends IService<ResultDict> {

    /**
     * 查询全部字典。
     *
     * @return 响应列表
     */
    List<ResultDictResponse> listAll();

    /**
     * 详情。
     *
     * @param id 主键
     * @return 响应；不存在返回 null
     */
    ResultDictResponse detail(Long id);

    /**
     * 按编码取字典。
     *
     * @param dictCode 字典编码
     * @return 响应；不存在返回 null
     */
    ResultDictResponse getByCode(String dictCode);

    /**
     * 新增字典。
     *
     * @param request 请求
     * @return 新主键
     */
    Long create(ResultDictCreateRequest request);

    /**
     * 更新字典（dictCode 不可改）。
     *
     * @param id      主键
     * @param request 请求
     * @return 是否成功
     */
    boolean update(Long id, ResultDictUpdateRequest request);

    /**
     * 删除字典（存在字典项时禁止）。
     *
     * @param id 主键
     * @return 是否成功
     */
    boolean delete(Long id);

    /**
     * 按字典编码查询启用字典项（按 sortNo 升序）。
     *
     * @param dictCode 字典编码
     * @return 响应列表
     */
    List<ResultDictItemResponse> listByCode(String dictCode);

    /**
     * 删除字典项（对应 §7.1 #40）。
     *
     * @param id 字典项主键
     * @return 是否成功
     */
    boolean deleteItem(Long id);

    /**
     * 新增字典项（对应 §7.1 #39）。
     *
     * @param request 请求
     * @return 新主键
     */
    Long createItem(ResultDictItemCreateRequest request);
}
