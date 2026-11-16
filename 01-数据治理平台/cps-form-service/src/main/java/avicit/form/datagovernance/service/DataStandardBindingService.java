package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dto.DataStandardItemVO;
import avicit.form.datagovernance.dto.StandardBindRequest;
import avicit.form.datagovernance.dao.BusinessMetaDao;
import avicit.form.datagovernance.dao.DataStandardBindingDao;
import avicit.form.datagovernance.dao.DataStandardItemDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 数据标准绑定服务
 *
 * @author datagovernance Team
 * @since 2026-07-22
 */
@Service
@DS("lcqd")
public class DataStandardBindingService {

    private static final Logger log = LoggerFactory.getLogger(DataStandardBindingService.class);

    @Autowired
    private DataStandardBindingDao bindingDao;

    @Autowired
    private BusinessMetaDao businessMetaDao;

    @Autowired
    private DataStandardItemDao itemDao;

    /**
     * 分页查询绑定关系
     */
    public PageResult<Map<String, Object>> getBindingPage(Map<String, Object> pageQuery) {
        Long itemId = toLong(pageQuery.get("itemId"));
        Long catalogId = toLong(pageQuery.get("catalogId"));
        String tableName = (String) pageQuery.get("tableName");
        Integer isCompliant = toInteger(pageQuery.get("isCompliant"));
        int pageNum = pageQuery.get("pageNum") != null ? Integer.parseInt(pageQuery.get("pageNum").toString()) : 1;
        int pageSize = pageQuery.get("pageSize") != null ? Integer.parseInt(pageQuery.get("pageSize").toString()) : 20;
        int offset = (pageNum - 1) * pageSize;

        List<Map<String, Object>> list = bindingDao.selectByPage(itemId, catalogId, tableName, isCompliant, offset, pageSize);
        int total = bindingDao.countByPage(itemId, catalogId, tableName, isCompliant);

        return new PageResult<>(list, total, pageNum, pageSize);
    }

    /**
     * 查询标准条目的绑定列表
     */
    public List<Map<String, Object>> getBindingsByItemId(Long itemId) {
        return bindingDao.selectByItemId(itemId);
    }

    /**
     * [锚点联动] 按锚点（表名+列名+可选表空间）反向查询已绑定的数据标准。
     *
     * @param tableName      表名
     * @param columnName     列名
     * @param tablespaceName 表空间名（可选，物理唯一锚点时传入）
     */
    public List<Map<String, Object>> getStandardsByAnchor(String tableName, String columnName, String tablespaceName) {
        log.info("锚点反向查询已绑标准, tableName={}, columnName={}, tablespaceName={}",
                tableName, columnName, tablespaceName);
        return bindingDao.findBindingsByAnchor(tableName, columnName, tablespaceName);
    }

    /**
     * 按字段反查「全部类型」的锚点（标准 / 数据元 / 术语）。
     *
     * <p>M1 统一绑定模型的价值出口：一个字段挂了哪些标准、哪些数据元、哪些术语，
     * 一次查询全部返回，前端可在一个区块内展示，无需分别调三个模块的接口。</p>
     *
     * @param tableName      表名
     * @param columnName     字段名
     * @param tablespaceName 表空间（可选）
     * @return 锚点列表；入参不完整时返回空列表（不抛异常）
     */
    public List<Map<String, Object>> getAllAnchorsByField(String tableName, String columnName,
                                                          String tablespaceName) {
        if (tableName == null || tableName.trim().isEmpty()
                || columnName == null || columnName.trim().isEmpty()) {
            return new java.util.ArrayList<>();
        }
        log.info("锚点全类型反查, tableName={}, columnName={}, tablespaceName={}",
                tableName, columnName, tablespaceName);
        List<Map<String, Object>> list =
                bindingDao.findAllAnchorsByField(tableName.trim(), columnName.trim(), tablespaceName);
        return list != null ? list : new java.util.ArrayList<>();
    }

    /**
     * 按术语反查已映射的字段（术语页「字段映射」tab 右侧）。
     *
     * @param termId 术语ID
     * @return 映射列表；termId 为空时返回空列表
     */
    /**
     * 按表批量取锚点，并按字段名分组返回。
     *
     * <p>元数据工作台「字段结构」一次拿到整表锚点，渲染时按列名直接取值，
     * 避免每个字段发一次请求。</p>
     *
     * @param tableName      表名
     * @param tablespaceName 表空间（可选）
     * @return 列名 → 锚点列表；表名为空时返回空 Map
     */
    /**
     * 落标缺口清单：已挂数据元/术语、但没有对应数据标准的字段。
     *
     * <p>统一绑定表带来的治理价值：旧实现只检查标准绑定，无法发现
     * “有语义锚点却缺标准约束”的字段。</p>
     *
     * @param tableName 表名（可选）
     * @return 缺口列表
     */
    public List<Map<String, Object>> getGapsWithoutStandard(String tableName) {
        String tn = (tableName == null || tableName.trim().isEmpty()) ? null : tableName.trim();
        List<Map<String, Object>> list = bindingDao.findGapsWithoutStandard(tn);
        return list != null ? list : new java.util.ArrayList<>();
    }

    public Map<String, List<Map<String, Object>>> getAnchorsGroupedByColumn(String tableName,
                                                                           String tablespaceName) {
        Map<String, List<Map<String, Object>>> grouped = new java.util.LinkedHashMap<>();
        if (tableName == null || tableName.trim().isEmpty()) {
            return grouped;
        }
        List<Map<String, Object>> rows = bindingDao.findAnchorsByTable(tableName.trim(), tablespaceName);
        if (rows == null || rows.isEmpty()) {
            return grouped;
        }
        for (Map<String, Object> row : rows) {
            Object colObj = row.get("COLUMN_NAME");
            if (colObj == null) continue;
            String column = String.valueOf(colObj);
            grouped.computeIfAbsent(column, k -> new java.util.ArrayList<>()).add(row);
        }
        log.debug("按表取锚点: table={}, 字段数={}, 锚点总数={}", tableName, grouped.size(), rows.size());
        return grouped;
    }

    public List<Map<String, Object>> getFieldsByTermId(Long termId) {
        if (termId == null) {
            return new java.util.ArrayList<>();
        }
        List<Map<String, Object>> list = bindingDao.findBindingsByTermId(termId);
        return list != null ? list : new java.util.ArrayList<>();
    }

    /**
     * 批量把术语映射到字段（幂等）。
     *
     * <p>逐条调用 insertTermBinding，语句内部用 NOT EXISTS 去重，
     * 因此重复提交不会产生脏数据；返回**实际新增**条数，便于前端准确提示。</p>
     *
     * @param termId 术语ID
     * @param fields 字段列表，每项含 tableName / columnName / tablespaceName(可选) / bindReason(可选)
     * @return 实际新增条数
     */
    public int bindTermFields(Long termId, List<Map<String, Object>> fields) {
        if (termId == null || fields == null || fields.isEmpty()) {
            return 0;
        }
        int inserted = 0;
        for (Map<String, Object> f : fields) {
            if (f == null) continue;
            String tableName = f.get("tableName") == null ? null : String.valueOf(f.get("tableName"));
            String columnName = f.get("columnName") == null ? null : String.valueOf(f.get("columnName"));
            if (tableName == null || tableName.trim().isEmpty()
                    || columnName == null || columnName.trim().isEmpty()) {
                continue;
            }
            String tablespaceName = f.get("tablespaceName") == null ? null : String.valueOf(f.get("tablespaceName"));
            String bindReason = f.get("bindReason") == null ? null : String.valueOf(f.get("bindReason"));
            try {
                inserted += bindingDao.insertTermBinding(termId, tableName.trim(),
                        columnName.trim(), tablespaceName, bindReason);
            } catch (Exception e) {
                log.warn("术语字段映射失败: termId={}, {}.{}, 原因: {}", termId, tableName, columnName, e.getMessage());
            }
        }
        log.info("术语字段映射完成: termId={}, 提交 {} 条, 实际新增 {} 条", termId, fields.size(), inserted);
        return inserted;
    }

    /**
     * 查询绑定详情
     */
    public Map<String, Object> getBindingDetail(Long id) {
        log.debug("查询绑定详情, id={}", id);
        return bindingDao.selectById(id);
    }

    /**
     * 绑定标准→表/列
     */
    public void bind(Map<String, Object> bindData) {
        normalizeTablespace(bindData);
        checkValueConstraintConflict(bindData);
        log.info("绑定标准→表/列, itemId={}, tableName={}, columnName={}, tablespaceName={}",
                bindData.get("itemId"), bindData.get("tableName"), bindData.get("columnName"),
                bindData.get("tablespaceName"));
        bindingDao.insert(bindData);
    }

    /**
     * 绑定标准→表/列（DTO 重载）。
     * <p>将 DTO 转为 Map 后委托给原 Map 方法，保持原业务逻辑不变。</p>
     *
     * @param request 数据标准绑定请求 DTO
     */
    public void bind(StandardBindRequest request) {
        // 将 DTO 转为 Map，保持与原 Map 方法一致的键
        Map<String, Object> bindData = new HashMap<>();
        if (request != null) {
            bindData.put("itemId", request.getItemId());
            bindData.put("tableName", request.getTableName());
            bindData.put("columnName", request.getColumnName());
            bindData.put("tablespaceName", request.getTablespaceName());
            bindData.put("bindType", request.getBindType());
            bindData.put("operator", request.getOperator());
        }
        bind(bindData);
    }

    /**
     * 批量绑定
     * <p>逐条调用单条 insert（其 selectKey 每次取新序列值），并用事务保证原子性。
     * 不能用 INSERT ALL + 序列：Oracle 中序列在 INSERT ALL 里只求值一次，会导致所有行同 ID、主键冲突。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchBind(List<Map<String, Object>> bindList) {
        // 同一张表在批内只解析一次表空间（原实现每条都查一次全表 → N+1）
        Map<String, String> tablespaceCache = new HashMap<>();
        for (Map<String, Object> item : bindList) {
            normalizeTablespace(item, tablespaceCache);
            checkValueConstraintConflict(item);
            bindingDao.insert(item);
        }
        log.info("批量绑定标准→表/列, 共{}条", bindList.size());
    }

    /**
     * 更新合规状态
     */
    public void updateCompliant(Long id, Integer isCompliant, String checkResult) {
        log.info("更新合规状态, id={}, isCompliant={}", id, isCompliant);
        bindingDao.updateCompliant(id, isCompliant, checkResult);
    }

    /**
     * 删除绑定
     */
    public void deleteBinding(Long id) {
        log.info("删除绑定, id={}", id);
        bindingDao.delete(id);
    }

    /**
     * 按条目ID批量删除
     */
    public void deleteBindingsByItemId(Long itemId) {
        log.info("按条目ID批量删除绑定, itemId={}", itemId);
        bindingDao.deleteByItemId(itemId);
    }

    /**
     * 合规统计
     */
    public List<Map<String, Object>> complianceStats() {
        return bindingDao.complianceStats();
    }

    /**
     * 按目录统计合规
     */
    public List<Map<String, Object>> complianceStatsByCatalog(Long catalogId) {
        return bindingDao.complianceStatsByCatalog(catalogId);
    }

    private Long toLong(Object obj) {
        if (obj == null) return null;
        if (obj instanceof Long) return (Long) obj;
        try {
            return Long.valueOf(obj.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer toInteger(Object obj) {
        if (obj == null) return null;
        if (obj instanceof Integer) return (Integer) obj;
        try {
            return Integer.valueOf(obj.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 兜底：保证 TABLESPACE_NAME 非空（配合 NOT NULL + 四列唯一约束）。
     * 正常链路前端已传表空间；此处仅对直连 API 或异常空值做防御性兜底。
     */
    private void normalizeTablespace(Map<String, Object> bindData) {
        normalizeTablespace(bindData, null);
    }

    private void normalizeTablespace(Map<String, Object> bindData, Map<String, String> cache) {
        if (bindData == null) return;
        String ts = (String) bindData.get("tablespaceName");
        if (ts != null && !ts.trim().isEmpty()) {
            bindData.put("tablespaceName", ts.trim());
            return;
        }
        String tableName = (String) bindData.get("tableName");
        String resolved = resolveTablespaceByName(tableName, cache);
        bindData.put("tablespaceName", resolved);
        log.warn("绑定的表空间为空，已按表名 {} 兜底为 {}", tableName, resolved);
    }

    /**
     * 值约束互斥校验：一个字段（表名+列名+表空间）只能绑定一个「值约束」标准。
     *
     * <p>值约束标准 = 定义了正则/值域/标准值（REGEX_PATTERN / VALUE_TYPE / STANDARD_VALUE
     * 任一非空）的标准条目。无论其 STANDARD_TYPE 标签是 NAMING 还是 FORMAT，只要两者都定义了
     * 值约束即视为冲突；纯命名类（无值约束）可与格式类等其它条目共存。</p>
     *
     * <p>校验时机：normalizeTablespace 之后、insert 之前。batchBind 在同一事务内逐条调用，
     * 因此同批中已插入的绑定也会被后续条目的 findBindingsByAnchor 命中。</p>
     */
    private void checkValueConstraintConflict(Map<String, Object> bindData) {
        if (bindData == null) return;
        Long itemId = toLong(bindData.get("itemId"));
        String tableName = (String) bindData.get("tableName");
        String columnName = (String) bindData.get("columnName");
        String tablespaceName = (String) bindData.get("tablespaceName");
        if (itemId == null || tableName == null || columnName == null) {
            // 缺少必要字段，交由 insert 的 NOT NULL 约束兜底，此处不拦截
            return;
        }

        DataStandardItemVO item = itemDao.selectById(itemId);
        if (item == null) {
            throw new DataGovernanceException("标准条目不存在，无法绑定：itemId=" + itemId);
        }

        // 当前条目未定义值约束（纯命名类等），可与任意条目共存，不拦截
        boolean newHasConstraint = hasValueConstraint(
                item.getRegexPattern(), item.getValueType(), item.getStandardValue());
        if (!newHasConstraint) {
            return;
        }

        List<Map<String, Object>> existing = bindingDao.findBindingsByAnchor(tableName, columnName, tablespaceName);
        for (Map<String, Object> b : existing) {
            boolean existsHasConstraint = hasValueConstraint(
                    (String) b.get("REGEX_PATTERN"),
                    (String) b.get("VALUE_TYPE"),
                    (String) b.get("STANDARD_VALUE"));
            if (existsHasConstraint) {
                Object existingName = b.get("ITEM_NAME");
                throw new DataGovernanceException(
                        "字段 " + tableName + "." + columnName + " 已绑定值约束标准「"
                                + (existingName == null ? "" : existingName) + "」，"
                                + "同一字段只能绑定一个值约束标准，请先解除原有绑定");
            }
        }
    }

    /**
     * 判断一条标准条目是否定义了值约束：正则（regexPattern）、值类型（valueType）、
     * 标准值（standardValue）任一非空即视为值约束。
     */
    private boolean hasValueConstraint(String regexPattern, String valueType, String standardValue) {
        return isNotBlank(regexPattern) || isNotBlank(valueType) || isNotBlank(standardValue);
    }

    private boolean isNotBlank(String s) {
        return s != null && !s.trim().isEmpty();
    }

    /**
     * 按表名解析所属表空间。
     *
     * <p>2026-11-06 修复：原实现遍历 {@code getAllTables()}，而该查询带 ROWNUM&lt;=50 截断，
     * 治理边界内其余 600+ 张表全部解析失败并被兜底成 "DEFAULT"（绑定到错误物理锚点）。
     * 现改为按表名精确查询；批内结果用 cache 去重，避免 N+1。</p>
     *
     * @param tableName 表名
     * @param cache     批内缓存（可为 null）
     * @return 表空间名，解析不到时返回 "DEFAULT"
     */
    private String resolveTablespaceByName(String tableName, Map<String, String> cache) {
        if (tableName == null || tableName.trim().isEmpty()) return "DEFAULT";
        String key = tableName.trim().toUpperCase();
        if (cache != null && cache.containsKey(key)) return cache.get(key);

        String ts;
        try {
            ts = businessMetaDao.findTablespaceByTableName(tableName.trim());
        } catch (Exception e) {
            log.warn("按表名解析表空间失败, tableName={}, 原因: {}", tableName, e.getMessage());
            ts = null;
        }
        String resolved = (ts != null && !ts.trim().isEmpty()) ? ts.trim() : "DEFAULT";
        if (cache != null) cache.put(key, resolved);
        return resolved;
    }

    /**
     * 【架构优化】获取表/列列表（含绑定状态，供绑定页面使用）。
     * 由 DataStandardBindingController→BusinessMetaDao/DataStandardBindingDao 直调迁移至 Service 层。
     *
     * @param catalogId 可选：目录ID，非空时仅合并该目录下标准条目的绑定，用于按目录联动「按表管理」。
     * @return 表列表，每项包含 tableName/owner/columns/bindingCount
     * @deprecated 底层 getAllTables 带 ROWNUM&lt;=50 截断（治理边界内实为 685 张表）。
     *             数据标准绑定页请改用 {@link #getTablesPageWithBindings}。
     */
    @Deprecated
    public List<Map<String, Object>> getTablesListWithBindings(Long catalogId) {
        return assembleTablesWithBindings(businessMetaDao.getAllTables(), catalogId);
    }

    /**
     * 按表空间 / 关键字筛选 + 分页获取「表 + 全量列（含绑定状态）」（2026-09-12 新增）。
     *
     * <p>替代原先「按表管理」直接复用 {@code getAllTables}（ROWNUM&lt;=50）导致
     * 只能看到 50/685 张表、且 CPS_MDS 的 329 张表全部不可达的问题。</p>
     *
     * @return 含 list / total / pageNum / pageSize 的分页结构
     */
    public Map<String, Object> getTablesPageWithBindings(Long catalogId, String tablespace,
                                                         String keyword, int pageNum, int pageSize) {
        return getTablesPageWithBindings(catalogId, tablespace, keyword, pageNum, pageSize, true);
    }

    /**
     * 同上，可指定是否附带列信息。
     *
     * <p>{@code withColumns=false} 时只返回表基本信息、不做「每表一次列表查询」 ——
     * 供「新建绑定」弹窗的表下拉使用（下拉只需要表名，逐表查列会带来无谓的 N+1）。</p>
     */
    public Map<String, Object> getTablesPageWithBindings(Long catalogId, String tablespace,
                                                         String keyword, int pageNum, int pageSize,
                                                         boolean withColumns) {
        int safePageNum = pageNum < 1 ? 1 : pageNum;
        int safePageSize = pageSize < 1 ? 10 : pageSize;
        int offset = (safePageNum - 1) * safePageSize;
        List<Map<String, Object>> tables = businessMetaDao.getTablesPaged(tablespace, keyword, offset, safePageSize);
        int total = businessMetaDao.countTables(tablespace, keyword);

        Map<String, Object> result = new LinkedHashMap<>();
        if (withColumns) {
            result.put("list", assembleTablesWithBindings(tables, catalogId));
        } else {
            List<Map<String, Object>> brief = new ArrayList<>();
            for (Map<String, Object> t : tables) {
                Map<String, Object> item = new LinkedHashMap<>();
                String tn = (String) t.getOrDefault("TABLE_NAME", t.get("tableName"));
                if (tn == null) {
                    continue;
                }
                item.put("tableName", tn);
                item.put("owner", t.getOrDefault("OWNER", t.get("owner")));
                item.put("tablespace", t.getOrDefault("TABLESPACE_NAME", t.get("tablespace")));
                brief.add(item);
            }
            result.put("list", brief);
        }
        result.put("total", total);
        result.put("pageNum", safePageNum);
        result.put("pageSize", safePageSize);
        return result;
    }

    /**
     * 查询单张表的全量列（含绑定状态）—— 供「新建绑定」弹窗选定表后加载字段使用。
     *
     * @param tablespace 表空间
     * @param tableName  表名
     * @return 列列表；表不存在时返回空列表
     */
    public List<Map<String, Object>> getTableColumnsWithBindings(String tablespace, String tableName) {
        if (tableName == null || tableName.trim().isEmpty()) {
            return new ArrayList<>();
        }
        Map<String, Object> table = new LinkedHashMap<>();
        table.put("TABLE_NAME", tableName.trim());
        table.put("TABLESPACE_NAME", tablespace);
        List<Map<String, Object>> assembled = assembleTablesWithBindings(
                java.util.Collections.singletonList(table), null);
        if (assembled.isEmpty()) {
            return new ArrayList<>();
        }
        Object cols = assembled.get(0).get("columns");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> columns = cols instanceof List ? (List<Map<String, Object>>) cols : new ArrayList<>();
        return columns;
    }

    /** 治理边界内的表空间清单（去重、升序）—— 供「按表管理」筛选与「新建绑定」弹窗使用 */
    public List<String> getTablespaceList() {
        return businessMetaDao.getTablespaces();
    }

    /**
     * 把物理表清单装配为「表 + 全量列（含绑定状态）」结构。
     *
     * <p>★ 去重与绑定匹配均以 (表空间, 表名, 列名) 为准：实测治理边界内有 13 个表名跨表空间同名，
     * 若仅用「表名」做键，会出现"给 A 表绑的标准显示在 B 表上"。历史绑定若未记录表空间，
     * 回退到 (表名, 列名) 匹配，保证既有数据展示不变。</p>
     */
    private List<Map<String, Object>> assembleTablesWithBindings(List<Map<String, Object>> tables, Long catalogId) {
        List<Map<String, Object>> allBindings = (catalogId != null)
                ? bindingDao.selectAllByCatalog(catalogId)
                : bindingDao.selectAll();

        // (表空间|表名|列名) → binding，用于为全量列合并绑定状态
        Map<String, Map<String, Object>> bindingByTsTableColumn = new HashMap<>();
        // 回退键：(表名|列名)，用于未记录表空间的历史绑定
        Map<String, Map<String, Object>> bindingByTableColumn = new HashMap<>();
        for (Map<String, Object> binding : allBindings) {
            String tn = (String) binding.get("TABLE_NAME");
            String cn = (String) binding.get("COLUMN_NAME");
            if (tn == null || cn == null) {
                continue;
            }
            String ts = (String) binding.get("TABLESPACE_NAME");
            bindingByTableColumn.put((tn + "|" + cn).toUpperCase(), binding);
            if (ts != null && !ts.isEmpty()) {
                bindingByTsTableColumn.put((ts + "|" + tn + "|" + cn).toUpperCase(), binding);
            }
        }

        // 【性能优化 2026-10】一次批量取本页全部表的列，替代原先「每张表一次 getTableColumns」的 N+1。
        // 先去重收集本页表名（仅传当前页，避免 IN 列表过大）。
        Set<String> pageTableNames = new LinkedHashSet<>();
        for (Map<String, Object> table : tables) {
            String tn = (String) table.getOrDefault("TABLE_NAME", table.get("tableName"));
            if (tn != null && !tn.isEmpty()) {
                pageTableNames.add(tn);
            }
        }
        // 分组键：① (表空间|表名) 精确键 —— 对应原 getTableColumns(tableName, tablespace) 的等值口径；
        //         ② (表名) 回退键 —— 对应 tablespace 为空时原方法「不加表空间过滤、返回该表名全部列」的口径。
        Map<String, List<Map<String, Object>>> columnsByTsTable = new HashMap<>();
        Map<String, List<Map<String, Object>>> columnsByTable = new HashMap<>();
        if (!pageTableNames.isEmpty()) {
            List<Map<String, Object>> batchRows =
                    businessMetaDao.getTableColumnsBatch(new ArrayList<>(pageTableNames));
            if (batchRows != null) {
                for (Map<String, Object> row : batchRows) {
                    Object tnObj = row.get("tableName");
                    if (tnObj == null) {
                        continue;
                    }
                    String tn = tnObj.toString();
                    String ts = row.get("tablespace") == null ? "" : row.get("tablespace").toString();
                    columnsByTsTable
                            .computeIfAbsent((ts + "|" + tn).toUpperCase(), k -> new ArrayList<>())
                            .add(row);
                    columnsByTable
                            .computeIfAbsent(tn.toUpperCase(), k -> new ArrayList<>())
                            .add(row);
                }
            }
        }

        List<Map<String, Object>> result = new ArrayList<>();
        Set<String> processedTables = new HashSet<>();

        for (Map<String, Object> table : tables) {
            String tableName = (String) table.getOrDefault("TABLE_NAME", table.get("tableName"));
            if (tableName == null) continue;

            String owner = (String) table.getOrDefault("OWNER", table.get("owner"));
            String tablespace = (String) table.getOrDefault("TABLESPACE_NAME", table.get("tablespace"));
            // 以 (表空间, 表名) 去重：同名不同表空间是两张不同的表
            String tableKey = ((tablespace == null ? "" : tablespace) + "|" + tableName).toUpperCase();
            if (!processedTables.add(tableKey)) continue;

            Map<String, Object> tableInfo = new LinkedHashMap<>();
            tableInfo.put("tableName", tableName);
            tableInfo.put("owner", owner);
            tableInfo.put("tablespace", tablespace);

            // 返回全量列（含未绑定列），使前端可对未绑定列发起新建绑定
            List<Map<String, Object>> columns = new ArrayList<>();
            int boundCount = 0;
            // 从批量结果按 (表空间|表名) 精确取列；tablespace 为空时回退到 (表名) 聚合口径（与原单表方法一致）
            List<Map<String, Object>> allColumns = (tablespace == null || tablespace.isEmpty())
                    ? columnsByTable.get(tableName.toUpperCase())
                    : columnsByTsTable.get((tablespace + "|" + tableName).toUpperCase());
            if (allColumns == null) {
                allColumns = java.util.Collections.emptyList();
            }
            for (Map<String, Object> c : allColumns) {
                String columnName = c.get("columnName") == null ? null : c.get("columnName").toString();
                Map<String, Object> colInfo = new LinkedHashMap<>();
                colInfo.put("columnName", columnName);
                colInfo.put("dataType", c.get("dataType"));
                // 先按 (表空间|表名|列名) 精确匹配；历史绑定未记录表空间时回退到 (表名|列名)
                String colTsKey = ((tablespace == null ? "" : tablespace) + "|" + tableName
                        + "|" + columnName).toUpperCase();
                Map<String, Object> binding = bindingByTsTableColumn.get(colTsKey);
                if (binding == null) {
                    binding = bindingByTableColumn.get((tableName + "|" + columnName).toUpperCase());
                }
                if (binding != null) {
                    colInfo.put("bindingId", binding.get("ID"));
                    colInfo.put("itemId", binding.get("ITEM_ID"));
                    colInfo.put("itemCode", binding.get("ITEM_CODE"));
                    colInfo.put("isCompliant", binding.get("IS_COMPLIANT"));
                    colInfo.put("standardType", binding.get("STANDARD_TYPE"));
                    colInfo.put("itemName", binding.get("ITEM_NAME"));
                    colInfo.put("catalogId", binding.get("CATALOG_ID"));
                    colInfo.put("catalogName", binding.get("CATALOG_NAME"));
                    boundCount++;
                } else {
                    colInfo.put("bindingId", null);
                    colInfo.put("itemId", null);
                    colInfo.put("itemCode", null);
                    colInfo.put("isCompliant", null);
                    colInfo.put("standardType", null);
                    colInfo.put("itemName", null);
                    colInfo.put("catalogId", null);
                    colInfo.put("catalogName", null);
                }
                columns.add(colInfo);
            }
            tableInfo.put("columns", columns);
            tableInfo.put("bindingCount", boundCount);
            result.add(tableInfo);
        }

        return result;
    }
}
