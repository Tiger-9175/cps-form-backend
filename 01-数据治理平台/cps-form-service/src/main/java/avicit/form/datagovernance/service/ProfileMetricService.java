package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dto.ProfileMetricCreateRequest;
import avicit.form.datagovernance.dto.ProfileMetricUpdateRequest;
import avicit.form.datagovernance.dao.ProfileMetricDefDao;
import avicit.form.datagovernance.entity.ProfileMetricDef;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 画像指标定义服务
 *
 * <p>功能描述：</p>
 * <ul>
 *   <li>指标定义的增删改查</li>
 *   <li>指标启用/禁用切换</li>
 *   <li>指标条件查询</li>
 * </ul>
 *
 * @author 系统生成
 * @since 2026-07-04
 */
@Service
@DS("lcqd")
public class ProfileMetricService {

    private static final Logger log = LoggerFactory.getLogger(ProfileMetricService.class);

    @Autowired
    private ProfileMetricDefDao profileMetricDefDao;

    /**
     * 查询指标定义列表
     *
     * @param metricType 指标类型（可选）
     * @param enabled 是否启用（可选，null表示全部）
     * @return 指标定义列表
     */
    public List<ProfileMetricDef> listMetrics(String metricType, Integer enabled) {
        log.debug("查询指标定义列表, metricType={}, enabled={}", metricType, enabled);
        if (metricType != null && !metricType.isEmpty() || enabled != null) {
            return profileMetricDefDao.findByConditions(metricType, enabled);
        }
        return profileMetricDefDao.findAll();
    }

    /**
     * 根据ID查询指标详情
     *
     * @param id 指标ID
     * @return 指标详情
     */
    public ProfileMetricDef getMetricById(Long id) {
        log.debug("查询指标详情, id={}", id);
        return profileMetricDefDao.findById(id);
    }

    /**
     * 新增指标定义
     *
     * <p>设置默认值：enabled=1（启用），sortOrder=0（排序）。</p>
     *
     * @param params 指标参数
     */
    public void addMetric(ProfileMetricDef entity) {
        log.info("新增指标定义, metricCode={}", entity.getMetricCode());
        // 设置默认值
        if (entity.getEnabled() == null) {
            entity.setEnabled(1);
        }
        if (entity.getSortOrder() == null) {
            entity.setSortOrder(0);
        }
        profileMetricDefDao.insert(entity);
    }

    /**
     * 修改指标定义
     *
     * @param params 指标参数，必须包含id
     */
    public void updateMetric(ProfileMetricDef entity) {
        log.info("修改指标定义, id={}", entity.getId());
        profileMetricDefDao.update(entity);
    }

    /**
     * 新增指标定义（DTO 重载）。
     * <p>将 DTO 转为 Map 后委托给原 Map 方法，保持原业务逻辑不变。</p>
     *
     * @param request 画像指标新增请求 DTO
     */
    public void addMetric(ProfileMetricCreateRequest request) {
        // 将 DTO 转为 Entity，保持与原 Map 方法一致的键值映射
        ProfileMetricDef entity = new ProfileMetricDef();
        if (request != null) {
            entity.setMetricCode(request.getMetricCode());
            entity.setMetricName(request.getMetricName());
            entity.setMetricType(request.getMetricType());
            entity.setMetricDesc(request.getDescription());
            entity.setApplyDataType(request.getApplyDataType());
            entity.setSqlTemplate(request.getSqlTemplate());
            entity.setResultType(request.getResultType());
            entity.setEnabled(request.getStatus());
            entity.setSortOrder(request.getSortOrder());
        }
        addMetric(entity);
    }

    /**
     * 修改指标定义（DTO 重载）。
     * <p>将 path id 与 DTO 字段一同转为 Map 后委托给原 Map 方法，保持原业务逻辑不变。</p>
     *
     * @param id 路径参数：指标 ID
     * @param request 画像指标更新请求 DTO
     */
    public void updateMetric(Long id, ProfileMetricUpdateRequest request) {
        // 将 path id 与 DTO 字段一同转为 Entity，保持与原 Map 方法一致的键值映射
        ProfileMetricDef entity = new ProfileMetricDef();
        entity.setId(id);
        if (request != null) {
            entity.setMetricCode(request.getMetricCode());
            entity.setMetricName(request.getMetricName());
            entity.setMetricType(request.getMetricType());
            entity.setMetricDesc(request.getDescription());
            entity.setApplyDataType(request.getApplyDataType());
            entity.setSqlTemplate(request.getSqlTemplate());
            entity.setResultType(request.getResultType());
            entity.setEnabled(request.getStatus());
            entity.setSortOrder(request.getSortOrder());
        }
        updateMetric(entity);
    }

    /**
     * 删除指标定义
     *
     * @param id 指标ID
     */
    public void deleteMetric(Long id) {
        log.info("删除指标定义, id={}", id);
        profileMetricDefDao.delete(id);
    }

    /**
     * 切换指标启用状态
     *
     * <p>启用变禁用，禁用变启用。</p>
     *
     * @param id 指标ID
     */
    public void toggleMetric(Long id) {
        log.info("切换指标启用状态, id={}", id);
        ProfileMetricDef metric = profileMetricDefDao.findById(id);
        if (metric != null) {
            Integer currentEnabled = metric.getEnabled();
            Integer newEnabled = (currentEnabled != null && currentEnabled == 1) ? 0 : 1;
            profileMetricDefDao.toggleEnabled(id, newEnabled);
        }
    }

    /**
     * 更新指标启用状态（直接设置目标状态）
     *
     * <p>与 toggleMetric 不同，本方法接受前端传入的目标状态值，适用于 PUT /{id}/status 接口。</p>
     *
     * @param id 指标ID
     * @param status 目标状态（1-启用，0-禁用）
     */
    public void updateStatus(Long id, Integer status) {
        log.info("更新指标启用状态, id={}, status={}", id, status);
        profileMetricDefDao.toggleEnabled(id, status);
    }

    /**
     * 获取所有启用的指标
     *
     * @return 启用的指标列表
     */
    public List<ProfileMetricDef> getAllEnabledMetrics() {
        return profileMetricDefDao.findAllEnabled();
    }
}
