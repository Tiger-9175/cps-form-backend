package avicit.form.resultshare.service;

import avicit.form.resultshare.common.RequestContext;
import avicit.form.resultshare.common.ResultShareException;
import avicit.form.resultshare.common.ResultSyncSqlGuard;
import avicit.form.resultshare.dao.ResultFieldDefDao;
import avicit.form.resultshare.dao.ResultSyncConfigDao;
import avicit.form.resultshare.dao.ResultSyncLogDao;
import avicit.form.resultshare.dao.ResultSyncMappingDao;
import avicit.form.resultshare.dto.ResultSyncColumnMeta;
import avicit.form.resultshare.dto.ResultSyncConfigResponse;
import avicit.form.resultshare.dto.ResultSyncConfigSaveRequest;
import avicit.form.resultshare.dto.ResultSyncMappingRequest;
import avicit.form.resultshare.dto.ResultSyncMappingResponse;
import avicit.form.resultshare.entity.ResultCategory;
import avicit.form.resultshare.entity.ResultFieldDef;
import avicit.form.resultshare.entity.ResultSyncConfig;
import avicit.form.resultshare.entity.ResultSyncLog;
import avicit.form.resultshare.entity.ResultSyncMapping;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * {@link IResultSyncConfigService} 实现。
 *
 * <p>保存流程（同一事务）：</p>
 * <ol>
 *   <li>校验分类可挂成果、SQL 只读单语句；</li>
 *   <li>执行列探查，拿到源列集合（<b>映射写错即报错，不静默丢列</b>）；</li>
 *   <li>校验每个映射：源列存在、目标字段属于本类型且启用、非附件/非多值、不重复；</li>
 *   <li>由主键列生成 {@code PK_EXPR}（{@code SUBSTR(TO_CHAR(...),1,200)}）；</li>
 *   <li>覆盖保存映射；解锁本次未出现的旧字段，锁定本次映射的字段。</li>
 * </ol>
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
@Service
@DS("lcqd")
public class ResultSyncConfigServiceImpl implements IResultSyncConfigService {

    /** 单次同步行数缺省值 */
    private static final int MAX_ROWS_DEFAULT = 500;

    /** 单次同步行数上限 */
    private static final int MAX_ROWS_LIMIT = 5000;

    /** 日志查询条数上限 */
    private static final int LOG_LIMIT_MAX = 200;

    /** 源主键表达式长度上限（对齐 RS_RECORD.EXTERNAL_ID VARCHAR2(200)） */
    private static final int EXTERNAL_ID_LENGTH = 200;

    /** 合法的冗余列语义 */
    private static final Set<String> ROLES = new LinkedHashSet<String>(
            Arrays.asList("CODE", "NAME", "YEAR", "OWNER", "ORG", "NONE"));

    @Autowired
    private ResultSyncConfigDao configDao;

    @Autowired
    private ResultSyncMappingDao mappingDao;

    @Autowired
    private ResultSyncLogDao logDao;

    @Autowired
    private ResultFieldDefDao fieldDefDao;

    @Autowired
    private IResultCategoryService categoryService;

    @Autowired
    private ResultSyncColumnProbeService probeService;

    // ==================== 读 ====================

    @Override
    @Transactional(readOnly = true)
    public ResultSyncConfigResponse detail(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        ResultSyncConfig config = configDao.selectByCategoryId(categoryId);
        if (config == null) {
            return null;
        }
        return toResponse(config);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isExecutable(Long categoryId) {
        if (categoryId == null) {
            return false;
        }
        ResultSyncConfig config = configDao.selectByCategoryId(categoryId);
        if (config == null || !"ENABLED".equalsIgnoreCase(config.getStatus())) {
            return false;
        }
        List<ResultSyncMapping> mappings = mappingDao.selectByConfigId(config.getId());
        if (mappings == null || mappings.isEmpty()) {
            return false;
        }
        for (ResultSyncMapping m : mappings) {
            if ("1".equals(m.getIsPk())) {
                return true;
            }
        }
        return false;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResultSyncLog> recentLogs(Long categoryId, int limit) {
        if (categoryId == null) {
            return new ArrayList<ResultSyncLog>();
        }
        int n = limit <= 0 ? 20 : Math.min(limit, LOG_LIMIT_MAX);
        List<ResultSyncLog> logs = logDao.selectRecentByCategory(categoryId, n);
        return logs == null ? new ArrayList<ResultSyncLog>() : logs;
    }

    // ==================== 写 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResultSyncConfigResponse save(ResultSyncConfigSaveRequest request) {
        requireAdmin();
        if (request == null) {
            throw new ResultShareException("请求不能为空");
        }
        Long categoryId = request.getCategoryId();
        if (categoryId == null) {
            throw new ResultShareException("成果类型不能为空");
        }
        ResultCategory category = categoryService.getById(categoryId);
        if (category == null) {
            throw new ResultShareException("成果类型不存在: " + categoryId);
        }
        if (!"1".equals(category.getCanHoldData())) {
            throw new ResultShareException("该成果类型不可挂成果，不能配置数据同步");
        }

        String sourceSql = ResultSyncSqlGuard.normalize(request.getSourceSql());

        // ① 列探查：映射必须命中真实列，杜绝"打错一个字整列静默消失"
        List<ResultSyncColumnMeta> columns = probeService.probe(sourceSql);
        Map<String, String> columnNames = new LinkedHashMap<String, String>();
        for (ResultSyncColumnMeta c : columns) {
            columnNames.put(c.getName().toUpperCase(), c.getName());
        }

        // ② 字段定义（同类型、启用）
        List<ResultFieldDef> defs = fieldDefDao.selectByCategoryId(categoryId);
        Map<String, ResultFieldDef> defMap = new HashMap<String, ResultFieldDef>();
        for (ResultFieldDef d : defs) {
            defMap.put(d.getFieldKey(), d);
        }

        // ③ 逐条校验映射
        List<ResultSyncMappingRequest> rows = request.getMappings();
        if (rows == null || rows.isEmpty()) {
            throw new ResultShareException("请至少配置一条字段映射");
        }
        List<ResultSyncMapping> toSave = new ArrayList<ResultSyncMapping>();
        List<ResultSyncMapping> pkMappings = new ArrayList<ResultSyncMapping>();
        Set<String> usedColumns = new HashSet<String>();
        Set<String> usedFieldKeys = new HashSet<String>();
        Set<String> usedRoles = new HashSet<String>();

        int index = 0;
        for (ResultSyncMappingRequest row : rows) {
            index++;
            if (row == null) {
                continue;
            }
            String rawColumn = trimToNull(row.getSourceColumn());
            if (rawColumn == null) {
                throw new ResultShareException("第 " + index + " 行未选择源列");
            }
            String column = columnNames.get(rawColumn.toUpperCase());
            if (column == null) {
                throw new ResultShareException("源列不存在于查询结果: " + rawColumn);
            }
            if (!usedColumns.add(column.toUpperCase())) {
                throw new ResultShareException("源列被重复映射: " + column);
            }

            boolean isPk = Boolean.TRUE.equals(row.getIsPk());
            String fieldKey = trimToNull(row.getFieldKey());
            if (fieldKey != null) {
                ResultFieldDef def = defMap.get(fieldKey);
                if (def == null) {
                    throw new ResultShareException("字段不存在或不属于该成果类型: " + fieldKey);
                }
                if (!"ENABLED".equalsIgnoreCase(def.getStatus())) {
                    throw new ResultShareException("字段已停用，不能参与同步: " + def.getFieldName());
                }
                if (!ResultSyncSqlGuard.isMappableFieldType(def.getFieldType())) {
                    throw new ResultShareException("该字段类型不支持同步映射（附件 / 多值字段不可映射）: "
                            + def.getFieldName());
                }
                if (!usedFieldKeys.add(fieldKey)) {
                    throw new ResultShareException("字段被重复映射: " + def.getFieldName());
                }
            } else if (!isPk) {
                throw new ResultShareException("第 " + index + " 行未选择目标字段");
            }

            String role = trimToNull(row.getSemanticRole());
            role = role == null ? "NONE" : role.toUpperCase();
            if (!ROLES.contains(role)) {
                throw new ResultShareException("不支持的语义角色: " + role);
            }
            if (!"NONE".equals(role) && !usedRoles.add(role)) {
                throw new ResultShareException("语义角色重复: " + role + "（编号/名称/年度/负责人/单位各只能配一个字段）");
            }

            ResultSyncMapping m = new ResultSyncMapping();
            m.setConfigId(null);
            m.setSourceColumn(column);
            m.setFieldKey(fieldKey);
            m.setIsPk(isPk ? "1" : "0");
            m.setSemanticRole(role);
            m.setSortNo(row.getSortNo() == null ? (long) (index * 10) : row.getSortNo());
            toSave.add(m);
            if (isPk) {
                pkMappings.add(m);
            }
        }

        if (toSave.isEmpty()) {
            throw new ResultShareException("请至少配置一条字段映射");
        }
        if (pkMappings.isEmpty()) {
            throw new ResultShareException("请至少指定一个主键列（用于增量去重）");
        }

        // 主键唯一性前置校验：重复键会让 MERGE 抛 ORA-30926、INSERT 撞唯一索引 ORA-00001
        String pkExpr = buildPkExpr(pkMappings);
        long duplicates = probeService.countDuplicateKeys(sourceSql, pkExpr);
        if (duplicates > 0) {
            throw new ResultShareException("源 SQL 的主键列存在 " + duplicates
                    + " 组重复值，请先在 SQL 中按主键去重后再保存");
        }

        String watermarkColumn = trimToNull(request.getWatermarkColumn());
        if (watermarkColumn != null) {
            String canonical = columnNames.get(watermarkColumn.toUpperCase());
            if (canonical == null) {
                throw new ResultShareException("增量列不存在于查询结果: " + watermarkColumn);
            }
            watermarkColumn = canonical;
        }

        // ④ 组装配置
        ResultSyncConfig exist = configDao.selectByCategoryId(categoryId);
        Set<String> oldFieldKeys = new LinkedHashSet<String>();
        if (exist != null) {
            List<ResultSyncMapping> old = mappingDao.selectByConfigId(exist.getId());
            if (old != null) {
                for (ResultSyncMapping m : old) {
                    if (m.getFieldKey() != null) {
                        oldFieldKeys.add(m.getFieldKey());
                    }
                }
            }
        }

        ResultSyncConfig config = exist == null ? new ResultSyncConfig() : exist;
        boolean sqlChanged = exist == null
                || !eq(exist.getSourceSql(), sourceSql)
                || !eq(exist.getWatermarkColumn(), watermarkColumn);

        config.setCategoryId(categoryId);
        config.setSourceSql(sourceSql);
        config.setPkExpr(pkExpr);
        config.setWatermarkColumn(watermarkColumn);
        config.setRecordStatus(normalizeRecordStatus(request.getRecordStatus()));
        config.setMaxRows(normalizeMaxRows(request.getMaxRows()));
        // 0 = 不启用；上限 7 天，避免配置成 0.5 天之类导致意外高频扫描
        config.setSyncIntervalMin(normalizeInterval(request.getSyncIntervalMin(), "自动同步间隔"));
        config.setFullCheckIntervalMin(normalizeInterval(request.getFullCheckIntervalMin(), "全量对账间隔"));
        config.setStatus(normalizeStatus(request.getStatus()));
        config.setRemark(request.getRemark());
        config.setUpdateBy(RequestContext.currentOperator());
        if (sqlChanged) {
            // 源 SQL 或增量列变了，旧水位失去意义
            config.setLastWatermark(null);
            config.setLastExternalId(null);
        }

        if (exist == null) {
            config.setCreateBy(RequestContext.currentOperator());
            configDao.insert(config);
        } else {
            configDao.updateById(config);
        }

        // ⑤ 覆盖保存映射
        mappingDao.deleteByConfigId(config.getId());
        for (ResultSyncMapping m : toSave) {
            m.setConfigId(config.getId());
            mappingDao.insert(m);
        }

        // ⑥ 字段加锁 / 解锁
        Set<String> newFieldKeys = new LinkedHashSet<String>(usedFieldKeys);
        Set<String> toUnlock = new LinkedHashSet<String>(oldFieldKeys);
        toUnlock.removeAll(newFieldKeys);
        if (!toUnlock.isEmpty()) {
            fieldDefDao.clearSyncFlag(categoryId, new ArrayList<String>(toUnlock));
        }
        if (!newFieldKeys.isEmpty()) {
            fieldDefDao.updateSyncFlag(config.getId(), categoryId, new ArrayList<String>(newFieldKeys));
        }

        return toResponse(config);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long categoryId) {
        requireAdmin();
        if (categoryId == null) {
            throw new ResultShareException("成果类型不能为空");
        }
        ResultSyncConfig config = configDao.selectByCategoryId(categoryId);
        if (config == null) {
            return false;
        }
        // 先解锁字段（历史值保留），再删映射与配置
        fieldDefDao.clearSyncFlagByConfigId(config.getId());
        mappingDao.deleteByConfigId(config.getId());
        configDao.deleteById(config.getId());
        return true;
    }

    // ==================== 内部辅助 ====================

    private ResultSyncConfigResponse toResponse(ResultSyncConfig config) {
        ResultSyncConfigResponse resp = ResultSyncConfigResponse.from(config);
        if (resp == null) {
            return null;
        }
        List<ResultSyncMapping> mappings = mappingDao.selectByConfigId(config.getId());
        Map<String, ResultFieldDef> defMap = new HashMap<String, ResultFieldDef>();
        for (ResultFieldDef d : fieldDefDao.selectByCategoryId(config.getCategoryId())) {
            defMap.put(d.getFieldKey(), d);
        }
        List<ResultSyncMappingResponse> items = new ArrayList<ResultSyncMappingResponse>();
        boolean hasPk = false;
        if (mappings != null) {
            for (ResultSyncMapping m : mappings) {
                ResultSyncMappingResponse item = ResultSyncMappingResponse.from(m);
                if (m.getFieldKey() != null) {
                    ResultFieldDef def = defMap.get(m.getFieldKey());
                    if (def != null) {
                        item.setFieldName(def.getFieldName());
                        item.setFieldType(def.getFieldType());
                    }
                }
                if ("1".equals(m.getIsPk())) {
                    hasPk = true;
                }
                items.add(item);
            }
        }
        resp.setMappings(items);
        resp.setExecutable("ENABLED".equalsIgnoreCase(config.getStatus()) && hasPk && !items.isEmpty());
        return resp;
    }

    /**
     * 由主键列生成源主键表达式：{@code SUBSTR(TO_CHAR(RS_SRC."COL"),1,200)}；
     * 多列时用 {@code |} 连接并对空值补 {@code ~}，避免整串为 NULL。
     */
    private String buildPkExpr(List<ResultSyncMapping> pkMappings) {
        StringBuilder sb = new StringBuilder();
        boolean multi = pkMappings.size() > 1;
        for (int i = 0; i < pkMappings.size(); i++) {
            if (i > 0) {
                sb.append("||'|'||");
            }
            String ref = ResultSyncSqlGuard.SOURCE_ALIAS + "."
                    + ResultSyncSqlGuard.quoteIdentifier(pkMappings.get(i).getSourceColumn());
            if (multi) {
                sb.append("NVL(TO_CHAR(").append(ref).append("),'~')");
            } else {
                sb.append("TO_CHAR(").append(ref).append(")");
            }
        }
        // SUBSTRB：EXTERNAL_ID 是 VARCHAR2(200) 字节，中文主键按字符截断会超长
        return "SUBSTRB(" + sb + ",1," + EXTERNAL_ID_LENGTH + ")";
    }

    private static String normalizeRecordStatus(String v) {
        if (v == null || v.trim().isEmpty()) {
            return "DRAFT";
        }
        String s = v.trim().toUpperCase();
        if (!"DRAFT".equals(s) && !"PUBLISHED".equals(s)) {
            throw new ResultShareException("不支持的采集记录状态: " + v);
        }
        return s;
    }

    private static String normalizeStatus(String v) {
        if (v == null || v.trim().isEmpty()) {
            return "ENABLED";
        }
        String s = v.trim().toUpperCase();
        if (!"ENABLED".equals(s) && !"DISABLED".equals(s)) {
            throw new ResultShareException("不支持的配置状态: " + v);
        }
        return s;
    }

    /**
     * 调度间隔校验：null → 0（不启用）；允许 0~10080 分钟（7 天）。
     *
     * @param v     提交值
     * @param label 字段中文名（用于错误提示）
     * @return 归一化后的分钟数
     */
    private static Long normalizeInterval(Long v, String label) {
        if (v == null) {
            return Long.valueOf(0L);
        }
        if (v.longValue() < 0L || v.longValue() > 10080L) {
            throw new ResultShareException(label + "需在 0~10080 分钟之间（0 表示不启用）");
        }
        return v;
    }

    private static Long normalizeMaxRows(Long v) {
        if (v == null) {
            return (long) MAX_ROWS_DEFAULT;
        }
        if (v < 1 || v > MAX_ROWS_LIMIT) {
            throw new ResultShareException("单次同步行数须在 1 ~ " + MAX_ROWS_LIMIT + " 之间");
        }
        return v;
    }

    private static void requireAdmin() {
        if (!RequestContext.isAdmin()) {
            throw new ResultShareException("您没有该操作权限");
        }
    }

    private static boolean eq(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }

    private static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
