package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.common.StandardType;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dto.DataStandardItemVO;
import avicit.form.datagovernance.dto.StandardItemBatchImportRequest;
import avicit.form.datagovernance.dao.DataStandardCatalogDao;
import avicit.form.datagovernance.dao.DataStandardItemDao;
import avicit.form.datagovernance.entity.DataStandardCatalog;
import avicit.form.datagovernance.entity.DataStandardItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据标准条目 Service 实现
 *
 * <p>继承 {@link BaseServiceImpl}，自动获得通用 CRUD 实现；
 * 同时通过注入 {@link DataStandardItemDao} 实现模块自定义业务方法
 * （分页查询、状态变更、统计、批量导入等）。</p>
 *
 * <p><b>设计说明</b>：</p>
 * <ul>
 *   <li>通用 CRUD（save/updateById/removeById/getById/list/page）由 BaseServiceImpl
 *       通过 {@link DataStandardItemDao} 提供，本类无需实现。</li>
 *   <li>业务方法依赖 DataStandardItemDao，分页/详情等查询通过 LEFT JOIN DG_DATA_STANDARD_CATALOG
 *       获取目录名称，结果以 {@link DataStandardItemVO} 返回。</li>
 *   <li>批量导入方法支持 AI 解析后的数据写入，含重复检查与错误统计。</li>
 * </ul>
 *
 * <p><b>P2-2 整改</b>：DAO 层返回类型由 Map 替换为 {@link DataStandardItemVO}；
 * addItem/updateItem 入参由 Map 替换为 {@link DataStandardItem}；
 * 批量导入内部构造 {@link DataStandardItem} 实体写入。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Service
@DS("lcqd")
public class DataStandardItemServiceImpl
        extends BaseServiceImpl<DataStandardItemDao, DataStandardItem>
        implements IDataStandardItemService {

    private static final Logger log = LoggerFactory.getLogger(DataStandardItemServiceImpl.class);

    /** 合法严重程度（对应 CK_STD_ITEM_SEVERITY 检查约束） */
    private static final List<String> VALID_SEVERITY = java.util.Arrays.asList(
            "SUGGESTED", "RECOMMENDED", "MANDATORY");

    /** 标准目录 DAO（用于批量导入时获取目录名称） */
    @Autowired
    private DataStandardCatalogDao catalogDao;

    /** 分页查询标准条目 */
    @Override
    public PageResult<DataStandardItemVO> getItemPage(Map<String, Object> pageQuery) {
        String keyword = (String) pageQuery.get("keyword");
        Long catalogId = toLong(pageQuery.get("catalogId"));
        String standardType = (String) pageQuery.get("standardType");
        String severity = (String) pageQuery.get("severity");
        String status = (String) pageQuery.get("status");
        int pageNum = pageQuery.get("pageNum") != null ? Integer.parseInt(pageQuery.get("pageNum").toString()) : 1;
        int pageSize = pageQuery.get("pageSize") != null ? Integer.parseInt(pageQuery.get("pageSize").toString()) : 20;
        int offset = (pageNum - 1) * pageSize;

        List<DataStandardItemVO> list = baseMapper.selectByPage(keyword, catalogId, standardType, severity, status, offset, pageSize);
        int total = baseMapper.countByPage(keyword, catalogId, standardType, severity, status);

        return new PageResult<>(list, total, pageNum, pageSize);
    }

    /** 查询条目详情 */
    @Override
    public DataStandardItemVO getItemDetail(Long id) {
        log.debug("查询标准条目详情, id={}", id);
        return baseMapper.selectById(id);
    }

    /** 按编码查询 */
    @Override
    public DataStandardItemVO getItemByCode(String itemCode) {
        return baseMapper.selectByCode(itemCode);
    }

    /** 按目录 ID 查询条目列表 */
    @Override
    public List<DataStandardItemVO> getItemsByCatalogId(Long catalogId) {
        return baseMapper.selectByCatalogId(catalogId);
    }

    /** 新增标准条目 */
    @Override
    public void addItem(DataStandardItem item) {
        log.info("新增标准条目, itemName={}, standardType={}", item.getItemName(), item.getStandardType());
        validateStandardType(item.getStandardType());
        // 兜底默认值，避免 NOT NULL 入库时报错
        if (item.getSeverity() == null || item.getSeverity().trim().isEmpty()) {
            item.setSeverity("RECOMMENDED");
        }
        if (item.getStatus() == null || item.getStatus().trim().isEmpty()) {
            item.setStatus("DRAFT");
        }
        if (item.getStandardValue() == null) item.setStandardValue("");
        if (item.getDescription() == null) item.setDescription("");
        if (item.getExamples() == null) item.setExamples("");
        if (item.getRegexPattern() == null) item.setRegexPattern("");
        // 填充审计字段
        String now = now();
        String who = currentUser();
        item.setCreateTime(now);
        item.setUpdateTime(now);
        item.setCreateBy(who);
        item.setUpdateBy(who);
        baseMapper.insert(item);
    }

    /** 更新标准条目 */
    @Override
    public void updateItem(DataStandardItem item) {
        log.info("更新标准条目, id={}", item.getId());
        validateStandardType(item.getStandardType());
        item.setUpdateTime(now());
        item.setUpdateBy(currentUser());
        baseMapper.update(item);
    }

    /** 更新条目状态 */
    @Override
    public void updateItemStatus(Long id, String status) {
        log.info("更新标准条目状态, id={}, status={}", id, status);
        baseMapper.updateStatus(id, status);
    }

    /** 删除标准条目 */
    @Override
    public void deleteItem(Long id) {
        log.info("删除标准条目, id={}", id);
        baseMapper.delete(id);
    }

    /** 按类型统计 */
    @Override
    public List<Map<String, Object>> countByType() {
        return baseMapper.countByType();
    }

    /** 按严重程度统计 */
    @Override
    public List<Map<String, Object>> countBySeverity() {
        return baseMapper.countBySeverity();
    }

    /** 按目录统计 */
    @Override
    public List<Map<String, Object>> countByCatalog() {
        return baseMapper.countByCatalog();
    }

    /**
     * 批量导入标准条目（AI 解析后批量写入）
     *
     * <p>处理逻辑：</p>
     * <ol>
     *   <li>校验 items 数组非空</li>
     *   <li>逐条检查 itemName 非空</li>
     *   <li>按名称+标准类型检查重复，重复则跳过</li>
     *   <li>生成条目编码（STD_时间戳_序号）</li>
     *   <li>构造 {@link DataStandardItem} 实体写入数据库，统计 imported/failed/skipped</li>
     * </ol>
     */
    @Override
    public Map<String, Object> batchImportItems(Map<String, Object> importData) {
        log.info("批量导入标准条目, catalogId={}", importData.get("catalogId"));
        Map<String, Object> result = new LinkedHashMap<>();

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) importData.get("items");
        if (items == null || items.isEmpty()) {
            result.put("imported", 0);
            result.put("failed", 0);
            result.put("skipped", 0);
            result.put("catalogName", "");
            return result;
        }

        Long catalogId = toLong(importData.get("catalogId"));
        int imported = 0;
        int failed = 0;
        int skipped = 0;

        for (Map<String, Object> item : items) {
            try {
                String itemName = (String) item.get("itemName");
                if (itemName == null || itemName.trim().isEmpty()) {
                    failed++;
                    continue;
                }

                String standardType = (String) item.getOrDefault("standardType", "NAMING");
                if (standardType == null || !StandardType.isValid(standardType)) {
                    // 非法标准类型会违反 CK_STD_ITEM_TYPE 检查约束，兜底为 NAMING
                    standardType = "NAMING";
                }
                String severity = (String) item.getOrDefault("severity", "RECOMMENDED");
                if (severity == null || !VALID_SEVERITY.contains(severity)) {
                    // 非法严重程度会违反 CK_STD_ITEM_SEVERITY 检查约束，兜底为 RECOMMENDED
                    severity = "RECOMMENDED";
                }

                // 检查重复（按名称+标准类型）
                DataStandardItemVO existing = baseMapper.selectByNameAndType(itemName.trim(), standardType);
                if (existing != null) {
                    skipped++;
                    continue;
                }

                // 构造 Entity 写入
                DataStandardItem entity = new DataStandardItem();
                entity.setCatalogId(catalogId);
                entity.setItemName(itemName.trim());
                entity.setItemCode("STD_" + System.currentTimeMillis() + "_" + imported);
                entity.setStandardType(standardType);
                entity.setSeverity(severity);
                entity.setStandardValue((String) item.getOrDefault("standardValue", ""));
                entity.setDescription((String) item.getOrDefault("description", ""));
                // 导入的条目默认进入「草稿」状态，DRAFT 是 CK_STD_ITEM_STATUS 的合法取值（ACTIVE 会违反约束）
                entity.setStatus("DRAFT");
                entity.setExamples("");
                entity.setRegexPattern("");
                String now = now();
                String who = currentUser();
                entity.setCreateTime(now);
                entity.setUpdateTime(now);
                entity.setCreateBy(who);
                entity.setUpdateBy(who);

                baseMapper.insert(entity);
                imported++;
            } catch (Exception e) {
                log.error("导入条目失败: {}", item.get("itemName"), e);
                failed++;
            }
        }

        // 获取目录名称
        String catalogName = "";
        try {
            if (catalogId != null) {
                DataStandardCatalog catalog = catalogDao.selectById(catalogId);
                if (catalog != null) {
                    catalogName = catalog.getCatalogName();
                }
            }
        } catch (Exception e) {
            log.warn("获取目录名称失败", e);
        }

        result.put("imported", imported);
        result.put("failed", failed);
        result.put("skipped", skipped);
        result.put("catalogName", catalogName);

        log.info("批量导入完成: imported={}, failed={}, skipped={}", imported, failed, skipped);
        return result;
    }

    /**
     * 批量导入标准条目（DTO 入参重载）
     * <p>将 DTO（catalogId + items）合并为 Map 后委托给 {@link #batchImportItems(Map)}。</p>
     */
    @Override
    public Map<String, Object> batchImportItems(StandardItemBatchImportRequest request) {
        Map<String, Object> importData = new HashMap<>();
        importData.put("catalogId", request.getCatalogId());
        importData.put("items", request.getItems());
        return batchImportItems(importData);
    }

    /** 校验标准类型合法性（统一枚举 {@link StandardType}） */
    private void validateStandardType(String standardType) {
        if (standardType == null || standardType.trim().isEmpty() || !StandardType.isValid(standardType)) {
            throw new DataGovernanceException("非法的标准类型: " + standardType);
        }
    }

    /** 安全转换 Object 为 Long */
    private Long toLong(Object obj) {
        if (obj == null) return null;
        if (obj instanceof Long) return (Long) obj;
        try {
            return Long.valueOf(obj.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 当前时间（与 BaseEntity 约定格式：yyyy-MM-dd HH:mm:ss） */
    private String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
    }

    /**
     * 当前操作人。
     * <p>优先从 MDC 读取（AuthFilter 注入 userId），其次从 X-User-Id 请求头读取，
     * 最终兜底为 {@code "SYSTEM"}，与 AuditLogAspect.getCurrentUser() 保持一致。</p>
     */
    private String currentUser() {
        try {
            String userId = MDC.get("userId");
            if (userId != null && !userId.trim().isEmpty()) return userId;
        } catch (Exception ignore) { /* ignore */ }
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest req = attrs.getRequest();
                String userId = req.getAttribute("userId") == null ? null : req.getAttribute("userId").toString();
                if (userId != null && !userId.trim().isEmpty()) return userId;
                String header = req.getHeader("X-User-Id");
                if (header != null && !header.trim().isEmpty()) return header;
            }
        } catch (Exception ignore) { /* ignore */ }
        return "SYSTEM";
    }
}
