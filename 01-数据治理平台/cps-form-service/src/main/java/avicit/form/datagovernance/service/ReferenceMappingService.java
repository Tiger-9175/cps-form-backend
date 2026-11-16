package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dao.ReferenceMappingDao;
import avicit.form.datagovernance.entity.ReferenceMapping;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 参考数据码值映射服务
 *
 * <p>对应数据标准菜单「参考数据管理 - 码值映射」：维护源系统码值与目标系统
 * 码值之间的对应关系。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-19
 */
@Service
@DS("lcqd")
public class ReferenceMappingService {

    private static final Logger log = LoggerFactory.getLogger(ReferenceMappingService.class);

    /** 源系统（业务域）固定清单：编码 -> 名称 */
    private static final Map<String, String> SOURCE_SYSTEMS = new LinkedHashMap<>();
    /** 目标系统（业务域）固定清单：编码 -> 名称 */
    private static final Map<String, String> TARGET_SYSTEMS = new LinkedHashMap<>();

    static {
        SOURCE_SYSTEMS.put("CORE", "核心系统");
        SOURCE_SYSTEMS.put("HR", "人力资源系统");
        SOURCE_SYSTEMS.put("FINANCE", "财务系统");
        TARGET_SYSTEMS.put("ERP", "企业资源计划");
        TARGET_SYSTEMS.put("CRM", "客户关系管理");
        TARGET_SYSTEMS.put("EHR", "人事管理系统");
    }

    @Autowired
    private ReferenceMappingDao mappingDao;

    /** 分页查询码值映射列表 */
    public PageResult<ReferenceMapping> getList(Map<String, Object> pageQuery) {
        String sourceSystem = (String) pageQuery.get("sourceSystem");
        String targetSystem = (String) pageQuery.get("targetSystem");
        String keyword = (String) pageQuery.get("keyword");
        int pageNum = pageQuery.get("pageNum") != null ? Integer.parseInt(pageQuery.get("pageNum").toString()) : 1;
        int pageSize = pageQuery.get("pageSize") != null ? Integer.parseInt(pageQuery.get("pageSize").toString()) : 20;
        int offset = (pageNum - 1) * pageSize;

        Map<String, Object> params = new HashMap<>();
        if (sourceSystem != null && !sourceSystem.trim().isEmpty()) {
            params.put("sourceSystem", sourceSystem.trim());
        }
        if (targetSystem != null && !targetSystem.trim().isEmpty()) {
            params.put("targetSystem", targetSystem.trim());
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            params.put("keyword", keyword.trim());
        }
        params.put("offset", offset);
        params.put("limit", pageSize);

        List<ReferenceMapping> list = mappingDao.findPage(params);
        int total = mappingDao.countPage(params);
        return new PageResult<>(list, total, pageNum, pageSize);
    }

    /** 查询源/目标系统选项 */
    public Map<String, Object> getSystemOptions() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sourceSystems", toOptions(SOURCE_SYSTEMS));
        result.put("targetSystems", toOptions(TARGET_SYSTEMS));
        return result;
    }

    /** 新增码值映射 */
    public void add(ReferenceMapping mapping) {
        log.info("新增参考数据码值映射, sourceCode={}, targetCode={}", mapping.getSourceCode(), mapping.getTargetCode());
        if (mapping.getStatus() == null || mapping.getStatus().trim().isEmpty()) {
            mapping.setStatus("已映射");
        }
        mapping.setSourceSystemName(resolveName(SOURCE_SYSTEMS, mapping.getSourceSystem(), mapping.getSourceSystemName()));
        mapping.setTargetSystemName(resolveName(TARGET_SYSTEMS, mapping.getTargetSystem(), mapping.getTargetSystemName()));
        mappingDao.insert(toMap(mapping));
    }

    /** 更新码值映射 */
    public void update(Long id, ReferenceMapping mapping) {
        log.info("更新参考数据码值映射, id={}", id);
        mapping.setSourceSystemName(resolveName(SOURCE_SYSTEMS, mapping.getSourceSystem(), mapping.getSourceSystemName()));
        mapping.setTargetSystemName(resolveName(TARGET_SYSTEMS, mapping.getTargetSystem(), mapping.getTargetSystemName()));
        Map<String, Object> params = toMap(mapping);
        params.put("id", id);
        mappingDao.update(params);
    }

    /** 删除码值映射 */
    public void delete(Long id) {
        log.info("删除参考数据码值映射, id={}", id);
        mappingDao.delete(id);
    }

    // ==================== 内部工具 ====================

    private List<Map<String, Object>> toOptions(Map<String, String> source) {
        List<Map<String, Object>> options = new ArrayList<>();
        for (Map.Entry<String, String> entry : source.entrySet()) {
            Map<String, Object> option = new LinkedHashMap<>();
            option.put("value", entry.getKey());
            option.put("label", entry.getValue());
            options.add(option);
        }
        return options;
    }

    private String resolveName(Map<String, String> dict, String code, String fallback) {
        if (code != null && dict.containsKey(code)) {
            return dict.get(code);
        }
        return fallback;
    }

    private Map<String, Object> toMap(ReferenceMapping m) {
        Map<String, Object> map = new HashMap<>();
        map.put("sourceSystem", m.getSourceSystem());
        map.put("sourceSystemName", m.getSourceSystemName());
        map.put("sourceCode", m.getSourceCode());
        map.put("sourceName", m.getSourceName());
        map.put("targetSystem", m.getTargetSystem());
        map.put("targetSystemName", m.getTargetSystemName());
        map.put("targetCode", m.getTargetCode());
        map.put("targetName", m.getTargetName());
        map.put("status", m.getStatus());
        return map;
    }
}
