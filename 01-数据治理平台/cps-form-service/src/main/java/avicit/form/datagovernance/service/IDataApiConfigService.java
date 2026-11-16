package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.dto.DataApiConfigCreateRequest;
import avicit.form.datagovernance.dto.DataApiConfigUpdateRequest;
import avicit.form.datagovernance.entity.DataApiConfig;

import java.util.List;
import java.util.Map;

/**
 * API 配置 Service 接口
 *
 * <p>继承 {@link IService}，自动获得通用 CRUD 契约；
 * 同时声明 API 配置模块自定义的业务方法，包括分页查询、统计、
 * 创建/更新/删除、审批、发布、下架、测试等。</p>
 *
 * <p><b>设计说明</b>：本接口的部分方法签名保留 Map 入参/出参，是因为
 * 底层 DataApiConfigDao 的部分查询直接返回 Map（动态字段），
 * 在 DAO 层未完全 Entity 化之前，Service 层需保持兼容。
 * 待 P1 阶段 DAO 层迁移完成后，可逐步替换为强类型。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public interface IDataApiConfigService extends IService<DataApiConfig> {

    /**
     * 分页查询 API 配置列表
     *
     * @param queryParams 查询参数（status/keyword/creator/pageNum/pageSize）
     * @return 分页结果
     */
    PageResult<DataApiConfig> getConfigList(Map<String, Object> queryParams);

    /**
     * 统计配置总数
     *
     * @param queryParams 查询参数
     * @return 数量
     */
    int countConfigs(Map<String, Object> queryParams);

    /**
     * 获取 API 配置详情
     *
     * @param id 配置 ID
     * @return 配置实体
     */
    DataApiConfig getConfigDetail(Long id);

    /**
     * 创建 API 配置
     *
     * @param configData 配置数据（含 creator 等字段）
     */
    void createConfig(Map<String, Object> configData);

    /**
     * 创建 API 配置（P3：DTO 重载，消除 Controller 层 DTO→Map 转换残留）
     *
     * <p>内部将 DTO 转换为 Map 后委托给 {@link #createConfig(Map)}，
     * 保留原 Map 方法以确保其他调用方不受影响。</p>
     *
     * @param request 强类型 DTO 请求体
     */
    void createConfig(DataApiConfigCreateRequest request);

    /**
     * 更新 API 配置
     *
     * @param configData 配置数据（含 id）
     */
    void updateConfig(Map<String, Object> configData);

    /**
     * 更新 API 配置（P3：DTO 重载，消除 Controller 层 DTO→Map 转换残留）
     *
     * <p>内部将 DTO 与路径参数 id 合并为 Map 后委托给 {@link #updateConfig(Map)}，
     * 保留原 Map 方法以确保其他调用方不受影响。</p>
     *
     * @param id      主键 ID
     * @param request 强类型 DTO 请求体
     */
    void updateConfig(Long id, DataApiConfigUpdateRequest request);

    /**
     * 删除 API 配置（仅 DRAFT 状态可删除）
     *
     * @param id 配置 ID
     */
    void deleteConfig(Long id);

    /**
     * 测试 API 配置（返回配置摘要）
     *
     * @param id 配置 ID
     * @return 配置摘要 Map
     */
    Map<String, Object> testConfig(Long id);

    /**
     * 审批通过
     *
     * @param id 配置 ID
     * @param approver 审批人
     */
    void approve(Long id, String approver);

    /**
     * 驳回
     *
     * @param id 配置 ID
     * @param approver 审批人
     */
    void reject(Long id, String approver);

    /**
     * 发布
     *
     * @param id 配置 ID
     */
    void publish(Long id);

    /**
     * 下架
     *
     * @param id 配置 ID
     */
    void deprecate(Long id);

    /**
     * 根据 ID 查询
     *
     * @param id 配置 ID
     * @return 配置实体
     */
    DataApiConfig findById(Long id);

    /**
     * 分页查询配置列表
     *
     * @param queryParams 查询参数
     * @return 分页结果
     */
    PageResult<DataApiConfig> findPage(Map<String, Object> queryParams);

    /**
     * 根据创建人查询
     *
     * @param creator 创建人
     * @return 配置列表
     */
    List<DataApiConfig> findByCreator(String creator);

    /**
     * 创建配置
     *
     * @param config 配置数据
     * @param creator 创建人
     */
    void create(Map<String, Object> config, String creator);

    /**
     * 更新配置
     *
     * @param id 配置 ID
     * @param config 配置数据
     */
    void update(Long id, Map<String, Object> config);
}
