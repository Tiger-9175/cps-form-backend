package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.dao.QualityMonitorItemDao;
import avicit.form.datagovernance.entity.QualityMonitorItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 监控条目服务
 *
 * <p>监控条目是「检查任务」的唯一范围来源，实现"检查严格按监控配置执行"。
 * 依据来源两类（与依据驱动口径一致）：</p>
 * <ol>
 *   <li><b>标准驱动</b>（{@code STANDARD_FIELD}）：绑定了标准条目的字段
 *       —— 有依据，可做字段级深检（值域/格式/非空/枚举）</li>
 *   <li><b>孤表驱动</b>（{@code ORPHAN_TABLE}）：孤立表（无关系配置 ∪ 无真实外键）
 *       —— 无字段级依据，只做表级结构检（孤表/缺主键/缺注释）</li>
 * </ol>
 *
 * <p><b>生成幂等性</b>：重复执行生成不会产生重复条目（按 ITEM_CODE 去重），
 * 也不会覆盖人工修改过的条目；如需重建可先调用 {@code reset=true} 清理自动生成的条目。</p>
 *
 * @author datagovernance Team
 * @since 2026-09-11
 */
@Service
@DS("lcqd")
public class QualityMonitorItemService {

    private static final Logger log = LoggerFactory.getLogger(QualityMonitorItemService.class);

    /** 来源类型：标准驱动（绑定标准条目的字段） */
    public static final String SOURCE_STANDARD = "STANDARD_FIELD";
    /** 来源类型：孤表驱动（孤立表） */
    public static final String SOURCE_ORPHAN = "ORPHAN_TABLE";

    /** 监控条目 DAO */
    @Autowired
    private QualityMonitorItemDao monitorItemDao;

    // ==================== 一、依据清单 ====================

    /**
     * 标准驱动清单：绑定了标准条目的字段。
     *
     * @return 字段清单，每项附加 checkItems（由标准类型推导的检查项）
     */
    public List<Map<String, Object>> listStandardFields() {
        List<Map<String, Object>> rows;
        try {
            rows = monitorItemDao.findStandardFields();
        } catch (Exception e) {
            log.error("查询标准绑定字段失败", e);
            throw new DataGovernanceException("查询标准绑定字段失败：" + e.getMessage(), e);
        }
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> m = new LinkedHashMap<String, Object>(row);
            // 避免跨库同名表导致 owner 为空
            if (m.get("tableOwner") == null) {
                m.put("tableOwner", "");
                m.put("ownerResolved", false);
            } else {
                m.put("ownerResolved", true);
            }
            String standardType = str(m.get("standardType"));
            m.put("checkItems", checkItemsOfStandard(standardType));
            m.put("standardTypeText", standardTypeText(standardType));
            result.add(m);
        }
        return result;
    }

    /**
     * 孤表清单：无关系配置 ∪ 无真实外键。
     *
     * @return 孤表清单，每项附加 orphanTypeText 与 checkItems
     */
    public List<Map<String, Object>> listOrphanTables() {
        List<Map<String, Object>> rows;
        try {
            rows = monitorItemDao.findOrphanTables();
        } catch (Exception e) {
            log.error("查询孤立表失败", e);
            throw new DataGovernanceException("查询孤立表失败：" + e.getMessage(), e);
        }
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> m = new LinkedHashMap<String, Object>(row);
            String orphanType = str(m.get("orphanType"));
            m.put("orphanTypeText", orphanTypeText(orphanType));
            m.put("checkItems", checkItemsOfOrphan(orphanType));
            result.add(m);
        }
        return result;
    }

    /**
     * 检查范围预览（P1-5）。
     *
     * <p>返回启用条目覆盖的表数与样例，口径与检查引擎
     * {@code scopeType='MONITOR_CONFIG'} 完全一致，供前端展示
     * "本次将扫描 N 张表"，避免用户对范围无感知。</p>
     *
     * @return 预览数据：tableCount / hasScope / sample（最多 50 条）
     */
    public Map<String, Object> scopePreview() {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        try {
            int total = monitorItemDao.countScopeTables();
            List<Map<String, Object>> sample = total > 0
                    ? monitorItemDao.findScopeTables(50)
                    : new ArrayList<Map<String, Object>>();
            result.put("tableCount", total);
            result.put("hasScope", total > 0);
            result.put("sample", sample);
            result.put("scopeType", "MONITOR_CONFIG");
            result.put("tip", total > 0
                    ? "将以这 " + total + " 张表作为检查范围（配置了才查）"
                    : "尚无启用条目，检查将扫描 0 张表——请先点击「生成监控条目」");
        } catch (Exception e) {
            log.error("查询检查范围预览失败", e);
            throw new DataGovernanceException("查询检查范围预览失败：" + e.getMessage(), e);
        }
        return result;
    }

    // ==================== 二、条目生成与维护 ====================

    /**
     * 依据清单生成监控条目。
     *
     * @param sourceType 来源类型：STANDARD_FIELD / ORPHAN_TABLE，为空表示两类都生成
     * @param reset      是否先清理该来源下自动生成的条目（人工新增的条目不受影响）
     * @param operator   操作人（留痕）
     * @return 生成结果：generated（新增数）/ skipped（已存在跳过数）/ removed（清理数）
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public Map<String, Object> generate(String sourceType, boolean reset, String operator) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        List<String> types = new ArrayList<String>();
        if (sourceType == null || sourceType.trim().isEmpty()) {
            types.add(SOURCE_STANDARD);
            types.add(SOURCE_ORPHAN);
        } else {
            String t = sourceType.trim().toUpperCase();
            if (!SOURCE_STANDARD.equals(t) && !SOURCE_ORPHAN.equals(t)) {
                throw new DataGovernanceException("不支持的来源类型：" + sourceType
                        + "，可选 " + SOURCE_STANDARD + " / " + SOURCE_ORPHAN);
            }
            types.add(t);
        }

        int generated = 0;
        int removed = 0;
        int candidateTotal = 0;
        List<Map<String, Object>> details = new ArrayList<Map<String, Object>>();

        for (String type : types) {
            // 1) 清理（可选）：只删自动生成的，保留人工条目
            if (reset) {
                removed += monitorItemDao.deleteAutoBySourceType(type);
            }

            // 2) 构造候选条目
            List<QualityMonitorItem> candidates = SOURCE_STANDARD.equals(type)
                    ? buildStandardItems(operator)
                    : buildOrphanItems(operator);
            candidateTotal += candidates.size();

            // 3) 批量插入（幂等：已存在跳过）
            int inserted = 0;
            if (!candidates.isEmpty()) {
                try {
                    inserted = monitorItemDao.batchInsert(candidates);
                } catch (Exception e) {
                    log.error("生成监控条目失败, sourceType={}", type, e);
                    throw new DataGovernanceException("生成监控条目失败：" + e.getMessage(), e);
                }
            }
            generated += inserted;

            Map<String, Object> d = new LinkedHashMap<String, Object>();
            d.put("sourceType", type);
            d.put("candidates", candidates.size());
            d.put("inserted", inserted);
            d.put("skipped", candidates.size() - inserted);
            details.add(d);
        }

        result.put("candidateTotal", candidateTotal);
        result.put("generated", generated);
        result.put("skipped", candidateTotal - generated);
        result.put("removed", removed);
        result.put("details", details);
        log.info("监控条目生成完成：来源={}, 候选={}, 新增={}, 清理={}", types, candidateTotal, generated, removed);
        return result;
    }

    /**
     * 分页查询监控条目。
     *
     * @param item 查询条件
     * @return 条目列表
     */
    public List<QualityMonitorItem> listItems(QualityMonitorItem item) {
        normalizePage(item);
        try {
            return monitorItemDao.selectPage(item);
        } catch (Exception e) {
            log.error("查询监控条目失败", e);
            throw new DataGovernanceException("查询监控条目失败：" + e.getMessage(), e);
        }
    }

    /**
     * 统计监控条目总数（与 {@link #listItems} 条件一致）。
     *
     * @param item 查询条件
     * @return 总条数
     */
    public int countItems(QualityMonitorItem item) {
        return monitorItemDao.selectCount(item);
    }

    /**
     * 监控条目概览：按来源分组的条目数与启用数，以及合并统计。
     *
     * @return 概览数据
     */
    public Map<String, Object> summary() {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        List<Map<String, Object>> groups;
        try {
            groups = monitorItemDao.countBySourceType();
        } catch (Exception e) {
            log.error("统计监控条目失败", e);
            throw new DataGovernanceException("统计监控条目失败：" + e.getMessage(), e);
        }
        int total = 0;
        int enabled = 0;
        int columnLevel = 0;
        int tableLevel = 0;
        for (Map<String, Object> g : groups) {
            String type = str(g.get("sourceType"));
            int t = intVal(g.get("total"));
            int e = intVal(g.get("enabled"));
            int c = intVal(g.get("columnLevel"));
            total += t;
            enabled += e;
            columnLevel += c;
            tableLevel += (t - c);
            g.put("sourceTypeText", sourceTypeText(type));
        }
        result.put("groups", groups);
        result.put("total", total);
        result.put("enabled", enabled);
        result.put("disabled", total - enabled);
        result.put("columnLevel", columnLevel);
        result.put("tableLevel", tableLevel);
        return result;
    }

    /**
     * 更新条目状态（启用/停用）。
     *
     * @param id       主键
     * @param status   ENABLED / DISABLED
     * @param operator 操作人
     * @return 影响行数
     */
    public int updateStatus(Long id, String status, String operator) {
        if (id == null) {
            throw new DataGovernanceException("条目 ID 不能为空");
        }
        String s = status == null ? "" : status.trim().toUpperCase();
        if (!"ENABLED".equals(s) && !"DISABLED".equals(s)) {
            throw new DataGovernanceException("不支持的状态：" + status + "，可选 ENABLED / DISABLED");
        }
        int n = monitorItemDao.updateStatus(id, s, operator);
        if (n == 0) {
            throw new DataGovernanceException("条目不存在：id=" + id);
        }
        log.info("监控条目状态更新：id={}, status={}, operator={}", id, s, operator);
        return n;
    }

    /**
     * 删除监控条目。
     *
     * @param id 主键
     * @return 影响行数
     */
    public int deleteItem(Long id) {
        if (id == null) {
            throw new DataGovernanceException("条目 ID 不能为空");
        }
        int n = monitorItemDao.deleteById(id);
        if (n == 0) {
            throw new DataGovernanceException("条目不存在：id=" + id);
        }
        log.info("监控条目已删除：id={}", id);
        return n;
    }

    // ==================== 内部构建方法 ====================

    /** 由标准驱动清单构建条目 */
    private List<QualityMonitorItem> buildStandardItems(String operator) {
        List<Map<String, Object>> fields = listStandardFields();
        List<QualityMonitorItem> items = new ArrayList<QualityMonitorItem>();
        for (Map<String, Object> f : fields) {
            String owner = str(f.get("tableOwner"));
            String table = str(f.get("tableName"));
            String column = str(f.get("columnName"));
            if (table == null || column == null) {
                continue;
            }
            QualityMonitorItem it = new QualityMonitorItem();
            Object sid = f.get("standardItemId");
            Long standardItemId = sid instanceof Number ? ((Number) sid).longValue() : null;
            // ★ ITEM_CODE 必须带上标准条目 ID。
            //   同一列可以绑定多条标准（如 MDS_ITEM.ITEM_CODE 同时挂「编码非空」「编码唯一」
            //   「编码命名」「编码格式」4 条），若 ITEM_CODE 只用 owner:table:column，
            //   这些条目会撞在同一幂等键上 —— 一次生成写入多行同码条目（实测 36 行仅 28 个不同码，
            //   重复 8 行），且之后重复生成时又被 NOT EXISTS 全部跳过，永远无法自愈。
            it.setItemCode(SOURCE_STANDARD + ":" + nvl(owner) + ":" + table + ":" + column
                    + ":" + (standardItemId == null ? "0" : standardItemId));
            it.setSourceType(SOURCE_STANDARD);
            it.setTableOwner(owner);
            it.setTableName(table);
            it.setColumnName(column);
            it.setTablespaceName(str(f.get("tablespaceName")));
            it.setStandardItemId(standardItemId);
            it.setStandardType(str(f.get("standardType")));
            it.setCheckItems(checkItemsOfStandard(str(f.get("standardType"))));
            it.setScopeLevel("COLUMN");
            it.setCreateBy(operator);
            items.add(it);
        }
        return items;
    }

    /** 由孤表清单构建条目 */
    private List<QualityMonitorItem> buildOrphanItems(String operator) {
        List<Map<String, Object>> tables = listOrphanTables();
        List<QualityMonitorItem> items = new ArrayList<QualityMonitorItem>();
        for (Map<String, Object> t : tables) {
            String owner = str(t.get("tableOwner"));
            String table = str(t.get("tableName"));
            if (table == null) {
                continue;
            }
            String orphanType = str(t.get("orphanType"));
            QualityMonitorItem it = new QualityMonitorItem();
            it.setItemCode(SOURCE_ORPHAN + ":" + nvl(owner) + ":" + table);
            it.setSourceType(SOURCE_ORPHAN);
            it.setTableOwner(owner);
            it.setTableName(table);
            it.setTablespaceName(str(t.get("tablespaceName")));
            it.setOrphanType(orphanType);
            it.setCheckItems(checkItemsOfOrphan(orphanType));
            it.setScopeLevel("TABLE");
            it.setRemark(orphanTypeText(orphanType));
            it.setCreateBy(operator);
            items.add(it);
        }
        return items;
    }

    /** 分页参数兜底与上限保护 */
    private void normalizePage(QualityMonitorItem item) {
        if (item.getPageNum() == null || item.getPageNum() < 1) {
            item.setPageNum(1);
        }
        if (item.getPageSize() == null || item.getPageSize() < 1) {
            item.setPageSize(20);
        }
        if (item.getPageSize() > 200) {
            item.setPageSize(200);
        }
    }

    // ==================== 字典映射 ====================

    /** 标准类型 → 应执行的检查项 */
    private String checkItemsOfStandard(String standardType) {
        if (standardType == null) {
            return "";
        }
        switch (standardType.toUpperCase()) {
            case "NULLABLE": return "NULL_RATE";
            case "FORMAT":   return "FORMAT";
            case "DOMAIN":   return "VALUE_RANGE";
            case "RELATION": return "MISSING_FOREIGN_KEY";
            case "NAMING":   return "NAMING_CONVENTION";
            case "CUSTOM":   return "CUSTOM_SQL";
            default:         return "";
        }
    }

    /** 孤立类型 → 应执行的检查项 */
    private String checkItemsOfOrphan(String orphanType) {
        if (orphanType == null) {
            return "ORPHAN_TABLE";
        }
        switch (orphanType.toUpperCase()) {
            // 配置层缺失：应补关系配置
            case "NO_CONFIG": return "RELATION_CONFIG_MISSING";
            // 物理层未落地：应建外键约束
            case "NO_FK":     return "MISSING_FOREIGN_KEY";
            // 真正的孤岛表：结构类检查
            case "BOTH":      return "ORPHAN_TABLE,MISSING_PRIMARY_KEY,MISSING_COMMENT";
            default:          return "ORPHAN_TABLE";
        }
    }

    /** 孤立类型中文名 */
    private String orphanTypeText(String orphanType) {
        if (orphanType == null) {
            return "";
        }
        switch (orphanType.toUpperCase()) {
            case "NO_CONFIG": return "无关系配置";
            case "NO_FK":     return "无真实外键";
            case "BOTH":      return "既无配置也无外键";
            case "NONE":      return "非孤立";
            default:          return orphanType;
        }
    }

    /** 标准类型中文名 */
    private String standardTypeText(String standardType) {
        if (standardType == null) {
            return "";
        }
        switch (standardType.toUpperCase()) {
            case "DOMAIN":   return "值域";
            case "FORMAT":   return "格式";
            case "RELATION": return "关系";
            case "NULLABLE": return "可空";
            case "NAMING":   return "命名";
            case "CUSTOM":   return "自定义";
            default:         return standardType;
        }
    }

    /** 来源类型中文名 */
    private String sourceTypeText(String sourceType) {
        if (sourceType == null) {
            return "";
        }
        if (SOURCE_STANDARD.equals(sourceType)) {
            return "标准驱动字段";
        }
        if (SOURCE_ORPHAN.equals(sourceType)) {
            return "孤立表";
        }
        return sourceType;
    }

    /** Object → String 安全转换 */
    private String str(Object o) {
        return o == null ? null : o.toString();
    }

    /** null → 占位符（用于拼接唯一键） */
    private String nvl(String s) {
        return (s == null || s.isEmpty()) ? "-" : s;
    }

    /** Object → int 安全转换 */
    private int intVal(Object o) {
        return o instanceof Number ? ((Number) o).intValue() : 0;
    }
}
