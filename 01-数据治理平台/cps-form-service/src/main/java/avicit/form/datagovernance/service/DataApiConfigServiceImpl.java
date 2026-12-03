package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.DataGovernanceConstants;
import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.common.MapUtils;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dto.DataApiConfigCreateRequest;
import avicit.form.datagovernance.dto.DataApiConfigUpdateRequest;
import avicit.form.datagovernance.dao.DataApiConfigDao;
import avicit.form.datagovernance.entity.DataApiConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * API 配置 Service 实现
 *
 * <p>继承 {@link BaseServiceImpl}，自动获得通用 CRUD 实现；
 * 同时通过注入 {@link DataApiConfigDao} 实现模块自定义业务方法
 * （分页查询、状态变更、审批流程、发布/下架等）。</p>
 *
 * <p><b>设计说明</b>：</p>
 * <ul>
 *   <li>通用 CRUD（save/updateById/removeById/getById/list/page）由 BaseServiceImpl
 *       通过 {@link DataApiConfigDao} 提供，本类无需实现。</li>
 *   <li>业务方法仍依赖 DataApiConfigDao，因为分页查询涉及动态条件、状态过滤等。</li>
 *   <li>API 生命周期：DRAFT → PENDING → PUBLISHED → DEPRECATED，
 *       状态变更需校验前置状态，由本类负责。</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Service
@DS("lcqd")
public class DataApiConfigServiceImpl
        extends BaseServiceImpl<DataApiConfigDao, DataApiConfig>
        implements IDataApiConfigService {

    private static final Logger log = LoggerFactory.getLogger(DataApiConfigServiceImpl.class);

    /** 分页查询 API 配置列表 */
    @Override
    public PageResult<DataApiConfig> getConfigList(Map<String, Object> queryParams) {
        return findPage(queryParams);
    }

    /** 统计配置总数 */
    @Override
    public int countConfigs(Map<String, Object> queryParams) {
        return baseMapper.countPage(queryParams);
    }

    /** 获取 API 配置详情 */
    @Override
    public DataApiConfig getConfigDetail(Long id) {
        if (id == null) {
            throw new DataGovernanceException("API 配置 ID 不能为空");
        }
        DataApiConfig config = baseMapper.findById(id);
        if (config == null) {
            throw new DataGovernanceException("API 配置不存在: " + id);
        }
        return config;
    }

    /** 创建 API 配置 */
    @Override
    public void createConfig(Map<String, Object> configData) {
        String creator = (String) configData.get("creator");
        if (creator == null || creator.trim().isEmpty()) {
            throw new DataGovernanceException("创建人不能为空");
        }
        create(configData, creator);
    }

    /**
     * 创建 API 配置（P3：DTO 重载）
     *
     * <p>将 DTO 转换为 Map 后委托给 {@link #createConfig(Map)}。
     * 转换逻辑集中在此处，避免 Controller 层出现 DTO→Map 转换残留。</p>
     */
    @Override
    public void createConfig(DataApiConfigCreateRequest request) {
        Map<String, Object> configData = new HashMap<>();
        configData.put("apiName", request.getApiName());
        configData.put("apiPath", request.getApiPath());
        configData.put("apiMode", request.getApiMode());
        configData.put("tableName", request.getTableName());
        configData.put("tablespaceName", request.getTablespaceName());
        configData.put("joinConfig", request.getJoinConfig());
        configData.put("selectedColumns", request.getSelectedColumns());
        configData.put("queryParams", request.getQueryParams());
        configData.put("description", request.getDescription());
        configData.put("pageSize", request.getPageSize());
        configData.put("creator", request.getCreatorName());
        configData.put("method", request.getMethod());
        configData.put("category", request.getCategory());
        createConfig(configData);
    }

    /** 更新 API 配置 */
    @Override
    public void updateConfig(Map<String, Object> configData) {
        Object idObj = configData.get("id");
        if (idObj == null) {
            throw new DataGovernanceException("API 配置 ID 不能为空");
        }
        Long id = ((Number) idObj).longValue();
        update(id, configData);
    }

    /**
     * 更新 API 配置（P3：DTO 重载）
     *
     * <p>将 DTO 与路径参数 id 合并为 Map 后委托给 {@link #updateConfig(Map)}。
     * 转换逻辑集中在此处，避免 Controller 层出现 DTO→Map 转换残留。</p>
     */
    @Override
    public void updateConfig(Long id, DataApiConfigUpdateRequest request) {
        Map<String, Object> configData = new HashMap<>();
        configData.put("id", id);
        configData.put("apiName", request.getApiName());
        configData.put("apiPath", request.getApiPath());
        configData.put("apiMode", request.getApiMode());
        configData.put("tableName", request.getTableName());
        configData.put("tablespaceName", request.getTablespaceName());
        configData.put("joinConfig", request.getJoinConfig());
        configData.put("selectedColumns", request.getSelectedColumns());
        configData.put("queryParams", request.getQueryParams());
        configData.put("description", request.getDescription());
        configData.put("pageSize", request.getPageSize());
        configData.put("method", request.getMethod());
        configData.put("category", request.getCategory());
        updateConfig(configData);
    }

    /** 删除 API 配置（仅 DRAFT 状态可删除） */
    @Override
    public void deleteConfig(Long id) {
        if (id == null) {
            throw new DataGovernanceException("API 配置 ID 不能为空");
        }
        DataApiConfig existing = baseMapper.findById(id);
        if (existing == null) {
            throw new DataGovernanceException("API 配置不存在: " + id);
        }
        if (!DataGovernanceConstants.API_STATUS_DRAFT.equals(existing.getStatus())) {
            throw new DataGovernanceException("只有草稿状态的 API 才能删除");
        }
        baseMapper.delete(id);
        log.info("API 配置已删除：id={}, apiName={}", id, existing.getApiName());
    }

    /** 测试 API 配置（返回配置摘要） */
    @Override
    public Map<String, Object> testConfig(Long id) {
        DataApiConfig config = baseMapper.findById(id);
        if (config == null) {
            throw new DataGovernanceException("API 配置不存在: " + id);
        }
        Map<String, Object> testInfo = new HashMap<>();
        testInfo.put("id", config.getId());
        testInfo.put("apiName", config.getApiName());
        testInfo.put("apiPath", config.getApiPath());
        testInfo.put("tableName", config.getTableName());
        testInfo.put("selectedColumns", config.getSelectedColumns());
        testInfo.put("queryParams", config.getQueryParams());
        testInfo.put("httpMethod", config.getHttpMethod());
        testInfo.put("pageSize", config.getPageSize());
        testInfo.put("status", config.getStatus());
        return testInfo;
    }

    /** 审批通过 */
    @Override
    public void approve(Long id, String approver) {
        DataApiConfig existing = baseMapper.findById(id);
        if (existing == null) {
            throw new DataGovernanceException("API 配置不存在: " + id);
        }
        if (!DataGovernanceConstants.API_STATUS_PENDING.equals(existing.getStatus())) {
            throw new DataGovernanceException("API 不在待审批状态，当前状态: " + existing.getStatus());
        }
        baseMapper.updateStatus(id, DataGovernanceConstants.API_STATUS_PUBLISHED, approver);
        log.info("API {} 审批通过，审批人: {}", id, approver);
    }

    /** 驳回 */
    @Override
    public void reject(Long id, String approver) {
        DataApiConfig existing = baseMapper.findById(id);
        if (existing == null) {
            throw new DataGovernanceException("API 配置不存在: " + id);
        }
        if (!DataGovernanceConstants.API_STATUS_PENDING.equals(existing.getStatus())) {
            throw new DataGovernanceException("API 不在待审批状态，当前状态: " + existing.getStatus());
        }
        baseMapper.updateStatus(id, DataGovernanceConstants.API_STATUS_DRAFT, approver);
        log.info("API {} 驳回，审批人: {}", id, approver);
    }

    /** 发布 */
    @Override
    public void publish(Long id) {
        DataApiConfig existing = baseMapper.findById(id);
        if (existing == null) {
            throw new DataGovernanceException("API 配置不存在: " + id);
        }
        baseMapper.updatePublishInfo(id, DataGovernanceConstants.API_STATUS_PUBLISHED);
        log.info("API {} 发布成功", id);
    }

    /** 下架 */
    @Override
    public void deprecate(Long id) {
        DataApiConfig existing = baseMapper.findById(id);
        if (existing == null) {
            throw new DataGovernanceException("API 配置不存在: " + id);
        }
        if (!DataGovernanceConstants.API_STATUS_PUBLISHED.equals(existing.getStatus())) {
            throw new DataGovernanceException("API 不在已发布状态，当前状态: " + existing.getStatus());
        }
        baseMapper.updateStatus(id, DataGovernanceConstants.API_STATUS_DEPRECATED, null);
        log.info("API {} 已下架", id);
    }

    // ===== 核心服务方法 =====

    /** 根据 ID 查询 */
    @Override
    public DataApiConfig findById(Long id) {
        return baseMapper.findById(id);
    }

    /** 分页查询配置列表 */
    @Override
    public PageResult<DataApiConfig> findPage(Map<String, Object> queryParams) {
        String status = (String) queryParams.get("status");
        String keyword = (String) queryParams.get("keyword");
        String creator = (String) queryParams.get("creator");
        int pageNum = MapUtils.getInteger(queryParams, "pageNum", 1);
        int pageSize = MapUtils.getInteger(queryParams, "pageSize", 20);

        Map<String, Object> params = new HashMap<>();
        params.put("status", status);
        params.put("keyword", keyword);
        params.put("creator", creator);
        int offset = (pageNum - 1) * pageSize;
        params.put("offset", offset);
        params.put("limit", pageSize);

        List<DataApiConfig> pageData = baseMapper.findPage(params);
        int total = baseMapper.countPage(params);

        return new PageResult<>(pageData, total, pageNum, pageSize);
    }

    /** 根据创建人查询 */
    @Override
    public List<DataApiConfig> findByCreator(String creator) {
        return baseMapper.findByCreator(creator);
    }

    /** 创建配置（P2：将 Map 转换为 Entity 后调用 DAO） */
    @Override
    public void create(Map<String, Object> config, String creator) {
        DataApiConfig entity = mapToEntity(config);
        entity.setCreator(creator);
        entity.setStatus(DataGovernanceConstants.API_STATUS_DRAFT);
        baseMapper.insert(entity);
        log.info("API 配置创建成功，创建人: {}", creator);
    }

    /** 更新配置（P2：将 Map 转换为 Entity 后调用 DAO） */
    @Override
    public void update(Long id, Map<String, Object> config) {
        DataApiConfig existing = baseMapper.findById(id);
        if (existing == null) {
            throw new DataGovernanceException("API 配置不存在: " + id);
        }
        if (!DataGovernanceConstants.API_STATUS_DRAFT.equals(existing.getStatus())
                && !DataGovernanceConstants.API_STATUS_REJECTED.equals(existing.getStatus())) {
            throw new DataGovernanceException("只有草稿或已驳回的 API 才能更新，当前状态: " + existing.getStatus());
        }
        DataApiConfig entity = mapToEntity(config);
        entity.setId(id);
        baseMapper.update(entity);
        log.info("API 配置更新成功: {}", id);
    }

    /**
     * 将 Map 转换为 DataApiConfig Entity（P2 辅助方法）
     *
     * <p>用于过渡期兼容 Controller 传入的 Map，后续 P3 阶段将直接接收 DTO。</p>
     */
    private DataApiConfig mapToEntity(Map<String, Object> map) {
        DataApiConfig entity = new DataApiConfig();
        entity.setApiName(getStr(map, "apiName"));
        entity.setApiPath(getStr(map, "apiPath"));
        entity.setApiMode(getStr(map, "apiMode"));
        entity.setTableName(getStr(map, "tableName"));
        entity.setTablespaceName(getStr(map, "tablespaceName"));
        entity.setJoinConfig(getStr(map, "joinConfig"));
        entity.setSelectedColumns(getStr(map, "selectedColumns"));
        entity.setQueryParams(getStr(map, "queryParams"));
        entity.setDescription(getStr(map, "description"));
        entity.setPageSize(getInt(map, "pageSize"));
        entity.setStatus(getStr(map, "status"));
        entity.setCreator(getStr(map, "creator"));
        return entity;
    }

    /** 安全获取 Map 中的字符串值 */
    private String getStr(Map<String, Object> map, String key) {
        Object val = map.get(key);
        return val != null ? val.toString() : null;
    }

    /** 安全获取 Map 中的整数值 */
    private Integer getInt(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val == null) return null;
        if (val instanceof Number) return ((Number) val).intValue();
        try { return Integer.valueOf(val.toString()); } catch (NumberFormatException e) { return null; }
    }
}
