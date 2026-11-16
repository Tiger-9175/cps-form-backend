package avicit.form.resultshare.service;

import avicit.form.resultshare.common.RequestContext;
import avicit.form.resultshare.common.ResultShareException;
import avicit.form.resultshare.dao.ResultFieldDefDao;
import avicit.form.resultshare.dao.ResultFieldValueDao;
import avicit.form.resultshare.dao.ResultRecordDao;
import avicit.form.resultshare.dao.ResultSyncConfigDao;
import avicit.form.resultshare.dao.ResultSyncLogDao;
import avicit.form.resultshare.dao.ResultSyncMappingDao;
import avicit.form.resultshare.dto.FieldTypeEnum;
import avicit.form.resultshare.dto.ResultSyncColumnMeta;
import avicit.form.resultshare.entity.ResultCategory;
import avicit.form.resultshare.entity.ResultFieldDef;
import avicit.form.resultshare.entity.ResultFieldValue;
import avicit.form.resultshare.common.ResultSyncSqlGuard;
import avicit.form.resultshare.entity.ResultSyncConfig;
import avicit.form.resultshare.entity.ResultSyncLog;
import avicit.form.resultshare.entity.ResultSyncMapping;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * {@link IResultSyncExecuteService} 实现。
 *
 * <h3>为什么用 TransactionTemplate 而不是 {@code @Transactional}</h3>
 * <p>失败时必须<b>留下一条失败日志</b>；若整个方法被 {@code @Transactional} 包住，
 * 抛异常会把日志一起回滚。故：批处理放进 {@link TransactionTemplate}，
 * 日志与「最近执行」更新放在事务外，天然自提交。</p>
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
@Service
@DS("lcqd")
public class ResultSyncExecuteServiceImpl implements IResultSyncExecuteService {

    /** 单条 SQL 的 IN 列表上限（Oracle 表达式上限 1000，留余量） */
    private static final int CHUNK_SIZE = 500;

    /** VALUE_TEXT 列宽（字节） */
    private static final int VALUE_TEXT_MAX = 2000;

    /** SEARCH_TEXT 列宽 */
    private static final int SEARCH_TEXT_MAX = 2000;

    /** TAGS_TEXT 列宽 */
    private static final int TAGS_TEXT_MAX = 1000;

    /** 结果摘要长度 */
    private static final int RESULT_SUMMARY_MAX = 500;

    /** 错误信息长度（与 RS_SYNC_LOG.ERROR_MSG 对齐） */
    private static final int ERROR_MSG_MAX = 2000;

    @Autowired
    private ResultSyncConfigDao configDao;

    @Autowired
    private ResultSyncMappingDao mappingDao;

    @Autowired
    private ResultSyncLogDao logDao;

    @Autowired
    private ResultFieldDefDao fieldDefDao;

    @Autowired
    private ResultRecordDao recordDao;

    /** 对账软删后让概览快照失效 */
    @Autowired
    private ResultCockpitService cockpitService;

    @Autowired
    private ResultFieldValueDao fieldValueDao;

    @Autowired
    private ResultSyncColumnProbeService probeService;

    @Autowired
    private ResultSyncSqlBuilder sqlBuilder;

    @Autowired
    private ResultSearchTextBuilder searchTextBuilder;

    @Autowired
    private IResultCategoryService categoryService;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Override
    public ResultSyncLog execute(Long categoryId) {
        requireAdmin();
        return executeInternal(categoryId);
    }

    @Override
    public ResultSyncLog executeInternal(Long categoryId) {
        if (categoryId == null) {
            throw new ResultShareException("成果类型不能为空");
        }
        ResultSyncConfig config = configDao.selectByCategoryId(categoryId);
        if (config == null) {
            throw new ResultShareException("该成果类型未配置数据同步");
        }
        if (!"ENABLED".equalsIgnoreCase(config.getStatus())) {
            throw new ResultShareException("该成果类型的数据同步配置已停用");
        }
        List<ResultSyncMapping> mappings = mappingDao.selectByConfigId(config.getId());
        if (mappings == null || mappings.isEmpty()) {
            throw new ResultShareException("该成果类型的数据同步未配置字段映射");
        }

        long start = System.currentTimeMillis();
        ResultSyncLog log;
        try {
            log = new TransactionTemplate(transactionManager)
                    .execute(status -> doExecute(config, mappings));
            if (log == null) {
                throw new ResultShareException("同步未返回结果");
            }
        } catch (Exception e) {
            String msg = brief(e);
            ResultSyncLog failed = baseLog(config);
            failed.setFailed(0L);
            failed.setResultStatus("FAILED");
            failed.setErrorMsg(truncate(msg, ERROR_MSG_MAX));
            failed.setElapsedMs(System.currentTimeMillis() - start);
            finish(config, failed, "失败：" + msg);
            throw new ResultShareException("同步失败：" + msg);
        }
        log.setElapsedMs(System.currentTimeMillis() - start);
        finish(config, log, summary(log));
        return log;
    }

    @Override
    public int reconcile(Long categoryId) {
        if (categoryId == null) {
            throw new ResultShareException("成果类型不能为空");
        }
        ResultSyncConfig config = configDao.selectByCategoryId(categoryId);
        if (config == null) {
            throw new ResultShareException("该成果类型未配置数据同步");
        }
        if (!"ENABLED".equalsIgnoreCase(config.getStatus())) {
            return 0;
        }

        // ① 源端全量主键（要求源 SQL 本身返回全量，否则会误删）
        String sql = "SELECT " + config.getPkExpr() + " AS EXT_ID FROM ( "
                + config.getSourceSql() + " ) " + ResultSyncSqlGuard.SOURCE_ALIAS;
        List<Map<String, Object>> rows = jdbc().queryForList(sql);
        Set<String> sourceIds = new HashSet<String>();
        for (Map<String, Object> row : rows) {
            String id = str(pick(row, "EXT_ID"));
            if (id != null) {
                sourceIds.add(id);
            }
        }

        // ② 目标端现有同步主键
        List<String> targetIds = recordDao.selectSyncExternalIds(categoryId);
        List<String> toDelete = new ArrayList<String>();
        if (targetIds != null) {
            for (String id : targetIds) {
                if (!sourceIds.contains(id)) {
                    toDelete.add(id);
                }
            }
        }

        // ③ 分批软删（进回收站，可恢复）
        int deleted = 0;
        final int chunkSize = 500;
        for (int i = 0; i < toDelete.size(); i += chunkSize) {
            int end = Math.min(i + chunkSize, toDelete.size());
            deleted += recordDao.markDeletedByExternalIds(categoryId,
                    new ArrayList<String>(toDelete.subList(i, end)));
        }

        configDao.updateLastFullCheck(config.getId());
        if (deleted > 0) {
            // 软删会改变概览口径，让快照失效
            cockpitService.invalidate();
        }
        return deleted;
    }

    // ==================== 事务内批处理 ====================

    private ResultSyncLog doExecute(ResultSyncConfig config, List<ResultSyncMapping> mappings) {
        ResultSyncLog log = baseLog(config);

        // ① 源列元数据（决定每列的取值表达式；失败即整批失败）
        Map<String, ResultSyncColumnMeta> columns = toColumnMap(
                probeService.probe(config.getSourceSql()));

        // ② 取本批游标
        int maxRows = config.getMaxRows() == null ? 500 : config.getMaxRows().intValue();
        if (maxRows < 1) {
            maxRows = 500;
        }
        ResultSyncSqlBuilder.SqlBundle cursor = sqlBuilder.buildCursor(config, mappings, columns, maxRows);
        List<Map<String, Object>> rows = jdbc().queryForList(cursor.getSql(), cursor.paramArray());
        log.setRowsRead((long) rows.size());
        log.setWatermarkFrom(config.getLastWatermark());

        if (rows.isEmpty()) {
            log.setInserted(0L);
            log.setUpdated(0L);
            log.setSkipped(0L);
            log.setFailed(0L);
            log.setResultStatus("EMPTY");
            return log;
        }

        List<String> externalIds = new ArrayList<String>(rows.size());
        String watermarkTo = null;
        String lastExternalId = null;
        for (Map<String, Object> row : rows) {
            String extId = str(pick(row, "EXT_ID"));
            if (extId == null) {
                continue;
            }
            externalIds.add(extId);
            lastExternalId = extId;
            String wm = str(pick(row, "WM"));
            if (wm != null) {
                watermarkTo = wm;
            }
        }
        if (externalIds.isEmpty()) {
            log.setInserted(0L);
            log.setUpdated(0L);
            log.setSkipped((long) rows.size());
            log.setFailed(0L);
            log.setResultStatus("EMPTY");
            return log;
        }

        String categoryCode = categoryCode(config.getCategoryId());
        String operator = RequestContext.currentOperator();
        Map<String, ResultFieldDef> defMap = toDefMap(config.getCategoryId());
        List<String> mappedFieldKeys = mappedFieldKeys(mappings);

        long inserted = 0L;
        long updated = 0L;
        List<Long> resultIds = new ArrayList<Long>();

        for (int from = 0; from < externalIds.size(); from += CHUNK_SIZE) {
            List<String> chunk = externalIds.subList(from, Math.min(from + CHUNK_SIZE, externalIds.size()));

            // ③ 主表新增
            ResultSyncSqlBuilder.SqlBundle insert =
                    sqlBuilder.buildInsert(config, mappings, columns, chunk, categoryCode, operator);
            inserted += jdbc().update(insert.getSql(), insert.paramArray());

            // ④ 主表更新（仅指纹变化且未被人工删除）
            ResultSyncSqlBuilder.SqlBundle update =
                    sqlBuilder.buildUpdate(config, mappings, columns, chunk, operator);
            updated += jdbc().update(update.getSql(), update.paramArray());

            // ⑤ 回定位本批目标记录
            List<Long> ids = recordDao.selectIdsByExternalIds(config.getCategoryId(), chunk);
            if (ids == null || ids.isEmpty()) {
                continue;
            }
            resultIds.addAll(ids);

            // ⑥ 只清映射字段的旧值（人工字段不动）
            ResultSyncSqlBuilder.SqlBundle del =
                    sqlBuilder.buildDeleteValues(config.getCategoryId(), mappedFieldKeys, ids);
            jdbc().update(del.getSql(), del.paramArray());

            // ⑦ 按值类型分三组重建映射字段值
            for (String groupKind : new String[]{
                    ResultSyncSqlBuilder.GROUP_TEXT,
                    ResultSyncSqlBuilder.GROUP_NUMBER,
                    ResultSyncSqlBuilder.GROUP_DATE}) {
                List<ResultSyncMapping> group = groupOf(mappings, defMap, groupKind);
                if (group.isEmpty()) {
                    continue;
                }
                ResultSyncSqlBuilder.SqlBundle valueSql = sqlBuilder.buildInsertValues(
                        config, group, groupKind, columns, defMap, chunk);
                if (valueSql != null) {
                    jdbc().update(valueSql.getSql(), valueSql.paramArray());
                }
            }
        }

        // ⑧ 检索聚合列重算（必须用完整值集，否则会抹掉人工补填字段的值）
        recomputeSearchText(config.getCategoryId(), resultIds);

        // ⑨ 水位推进（与业务写入同事务，失败一起回滚）
        if (trimToNull(config.getWatermarkColumn()) != null && watermarkTo != null) {
            configDao.updateWatermark(config.getId(), watermarkTo, lastExternalId);
            log.setWatermarkTo(watermarkTo);
        }

        // ⑩ 统计被截断的字段值（超长按字节截断：不失败，但必须让用户知道）
        log.setTruncatedCnt(countTruncated(resultIds, mappedFieldKeys));

        log.setInserted(inserted);
        log.setUpdated(updated);
        log.setSkipped(Math.max(0L, log.getRowsRead() - inserted - updated));
        log.setFailed(0L);
        log.setResultStatus("SUCCESS");
        return log;
    }

    /**
     * 统计本批次被截断的字段值数量。
     *
     * <p>{@code VALUE_TEXT} 2000 字节、{@code SEARCH_TEXT} 2000 字节都是 BYTE 语义，
     * 超长内容由 {@code SUBSTRB} 截断——不会报 ORA-12899，但内容确实丢了尾部。
     * 这里统计"达到上限"的值，让界面能给用户一个明确提示。</p>
     *
     * @param resultIds 本批目标记录主键
     * @param fieldKeys 本配置映射的字段键
     * @return 疑似被截断的字段值数量
     */
    private long countTruncated(List<Long> resultIds, List<String> fieldKeys) {
        if (resultIds == null || resultIds.isEmpty()) {
            return 0L;
        }
        long total = 0L;
        for (int from = 0; from < resultIds.size(); from += CHUNK_SIZE) {
            List<Long> chunk = resultIds.subList(from, Math.min(from + CHUNK_SIZE, resultIds.size()));
            List<Object> idArgs = new ArrayList<Object>();
            StringBuilder in = new StringBuilder();
            for (int i = 0; i < chunk.size(); i++) {
                in.append(i == 0 ? "?" : ",?");
                idArgs.add(chunk.get(i));
            }

            // 值表：映射字段中达到 2000 字节的
            if (fieldKeys != null && !fieldKeys.isEmpty()) {
                StringBuilder keys = new StringBuilder();
                for (int i = 0; i < fieldKeys.size(); i++) {
                    keys.append(i == 0 ? "?" : ",?");
                }
                List<Object> args = new ArrayList<Object>(idArgs);
                args.addAll(fieldKeys);
                String sql = "SELECT COUNT(*) FROM RS_FIELD_VALUE V WHERE V.RESULT_ID IN (" + in + ")"
                        + " AND V.FIELD_KEY IN (" + keys + ")"
                        + " AND V.VALUE_TEXT IS NOT NULL AND LENGTHB(V.VALUE_TEXT) >= " + VALUE_TEXT_MAX;
                Long n = jdbc().queryForObject(sql, Long.class, args.toArray());
                total += (n == null ? 0L : n.longValue());
            }

            // 主表：检索聚合列达到上限的
            String sql2 = "SELECT COUNT(*) FROM RS_RECORD R WHERE R.ID IN (" + in + ")"
                    + " AND R.SEARCH_TEXT IS NOT NULL AND LENGTHB(R.SEARCH_TEXT) >= " + SEARCH_TEXT_MAX;
            Long m = jdbc().queryForObject(sql2, Long.class, idArgs.toArray());
            total += (m == null ? 0L : m.longValue());
        }
        return total;
    }

    // ==================== 收尾：检索列重算 ====================

    private void recomputeSearchText(Long categoryId, List<Long> resultIds) {
        if (resultIds == null || resultIds.isEmpty()) {
            return;
        }
        List<ResultFieldDef> defs = enabledDefs(categoryId);
        for (int from = 0; from < resultIds.size(); from += CHUNK_SIZE) {
            List<Long> chunk = resultIds.subList(from, Math.min(from + CHUNK_SIZE, resultIds.size()));
            List<ResultFieldValue> values = fieldValueDao.selectByResultIds(chunk);
            Map<Long, List<ResultFieldValue>> byResult = new HashMap<Long, List<ResultFieldValue>>();
            if (values != null) {
                for (ResultFieldValue v : values) {
                    List<ResultFieldValue> list = byResult.get(v.getResultId());
                    if (list == null) {
                        list = new ArrayList<ResultFieldValue>();
                        byResult.put(v.getResultId(), list);
                    }
                    list.add(v);
                }
            }
            for (Long id : chunk) {
                Map<String, Object> valueMap = toValueMap(byResult.get(id));
                String search = searchTextBuilder.buildSearchText(defs, valueMap);
                String tags = searchTextBuilder.buildTagsText(defs, valueMap);
                // ★ 目标列是 BYTE 语义（SEARCH_TEXT 2000 / TAGS_TEXT 1000 字节），必须按字节截断
                recordDao.updateSearchText(id,
                        truncateBytes(search, SEARCH_TEXT_MAX),
                        truncateBytes(tags, TAGS_TEXT_MAX));
            }
        }
    }

    private Map<String, Object> toValueMap(List<ResultFieldValue> list) {
        Map<String, Object> out = new LinkedHashMap<String, Object>();
        if (list == null) {
            return out;
        }
        for (ResultFieldValue v : list) {
            if (v.getFieldKey() == null) {
                continue;
            }
            Object display = v.getValueText() != null ? v.getValueText()
                    : (v.getValueNum() != null ? v.getValueNum() : v.getValueDate());
            if (isMultiType(v.getFieldType())) {
                Object cur = out.get(v.getFieldKey());
                List<Object> multi;
                if (cur instanceof List) {
                    @SuppressWarnings("unchecked")
                    List<Object> casted = (List<Object>) cur;
                    multi = casted;
                } else {
                    multi = new ArrayList<Object>();
                    out.put(v.getFieldKey(), multi);
                }
                multi.add(display);
            } else if (!out.containsKey(v.getFieldKey())) {
                out.put(v.getFieldKey(), display);
            }
        }
        return out;
    }

    // ==================== 收尾：日志与最近执行 ====================

    private void finish(ResultSyncConfig config, ResultSyncLog log, String lastResult) {
        try {
            log.setRunTime(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
            logDao.insert(log);
            configDao.updateLastRun(config.getId(), truncate(lastResult, RESULT_SUMMARY_MAX));
        } catch (Exception ignore) {
            // 留痕失败不影响主流程（此时业务结果已确定）
        }
    }

    private ResultSyncLog baseLog(ResultSyncConfig config) {
        ResultSyncLog log = new ResultSyncLog();
        log.setConfigId(config.getId());
        log.setCategoryId(config.getCategoryId());
        log.setOperator(RequestContext.currentOperator());
        log.setRowsRead(0L);
        log.setInserted(0L);
        log.setUpdated(0L);
        log.setSkipped(0L);
        log.setFailed(0L);
        log.setElapsedMs(0L);
        log.setWatermarkFrom(config.getLastWatermark());
        return log;
    }

    private static String summary(ResultSyncLog log) {
        if ("EMPTY".equals(log.getResultStatus())) {
            return "已追平（无待同步数据）";
        }
        return "读 " + log.getRowsRead() + " / 增 " + log.getInserted()
                + " / 改 " + log.getUpdated() + " / 跳过 " + log.getSkipped();
    }

    // ==================== 辅助 ====================

    private JdbcTemplate jdbc() {
        return new JdbcTemplate(dataSource);
    }

    private Map<String, ResultSyncColumnMeta> toColumnMap(List<ResultSyncColumnMeta> columns) {
        Map<String, ResultSyncColumnMeta> map = new LinkedHashMap<String, ResultSyncColumnMeta>();
        if (columns != null) {
            for (ResultSyncColumnMeta c : columns) {
                map.put(c.getName().toUpperCase(), c);
            }
        }
        return map;
    }

    private Map<String, ResultFieldDef> toDefMap(Long categoryId) {
        Map<String, ResultFieldDef> map = new HashMap<String, ResultFieldDef>();
        List<ResultFieldDef> defs = fieldDefDao.selectByCategoryId(categoryId);
        if (defs != null) {
            for (ResultFieldDef d : defs) {
                map.put(d.getFieldKey(), d);
            }
        }
        return map;
    }

    private List<ResultFieldDef> enabledDefs(Long categoryId) {
        List<ResultFieldDef> out = new ArrayList<ResultFieldDef>();
        List<ResultFieldDef> defs = fieldDefDao.selectByCategoryId(categoryId);
        if (defs != null) {
            for (ResultFieldDef d : defs) {
                if ("ENABLED".equalsIgnoreCase(d.getStatus())) {
                    out.add(d);
                }
            }
        }
        return out;
    }

    private static List<String> mappedFieldKeys(List<ResultSyncMapping> mappings) {
        Set<String> keys = new LinkedHashSet<String>();
        for (ResultSyncMapping m : mappings) {
            if (m.getFieldKey() != null) {
                keys.add(m.getFieldKey());
            }
        }
        return new ArrayList<String>(keys);
    }

    private static List<ResultSyncMapping> groupOf(List<ResultSyncMapping> mappings,
                                                   Map<String, ResultFieldDef> defMap,
                                                   String groupKind) {
        List<ResultSyncMapping> out = new ArrayList<ResultSyncMapping>();
        for (ResultSyncMapping m : mappings) {
            if (m.getFieldKey() == null) {
                continue;
            }
            ResultFieldDef def = defMap.get(m.getFieldKey());
            if (def == null) {
                continue;
            }
            if (groupKind.equals(ResultSyncSqlBuilder.groupOf(def.getFieldType()))) {
                out.add(m);
            }
        }
        return out;
    }

    private String categoryCode(Long categoryId) {
        ResultCategory category = categoryService.getById(categoryId);
        if (category == null || category.getCategoryCode() == null) {
            throw new ResultShareException("成果类型不存在或缺少编码");
        }
        return category.getCategoryCode();
    }

    private static boolean isMultiType(String fieldType) {
        return fieldType != null && FieldTypeEnum.isValid(fieldType)
                && FieldTypeEnum.of(fieldType).isMultiValue();
    }

    /** 大小写不敏感取值（Oracle 未加引号的别名通常返回大写） */
    private static Object pick(Map<String, Object> row, String key) {
        if (row == null) {
            return null;
        }
        if (row.containsKey(key)) {
            return row.get(key);
        }
        for (Map.Entry<String, Object> e : row.entrySet()) {
            if (e.getKey() != null && e.getKey().equalsIgnoreCase(key)) {
                return e.getValue();
            }
        }
        return null;
    }

    private static String str(Object o) {
        if (o == null) {
            return null;
        }
        String s = String.valueOf(o).trim();
        return s.isEmpty() ? null : s;
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }

    /**
     * 按 UTF-8 字节数截断（且不截断半个字符）。
     *
     * <p>库内 VARCHAR2 为 BYTE 语义（AL32UTF8），按字符截断会让中文串超长触发 ORA-12899。</p>
     *
     * @param s        原串
     * @param maxBytes 字节上限
     * @return 截断后的串
     */
    private static String truncateBytes(String s, int maxBytes) {
        if (s == null) {
            return null;
        }
        try {
            if (s.getBytes("UTF-8").length <= maxBytes) {
                return s;
            }
            int end = s.length();
            while (end > 0 && s.substring(0, end).getBytes("UTF-8").length > maxBytes) {
                end--;
            }
            return s.substring(0, end);
        } catch (java.io.UnsupportedEncodingException e) {
            return truncate(s, maxBytes);
        }
    }

    private static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static void requireAdmin() {
        if (!RequestContext.isAdmin()) {
            throw new ResultShareException("您没有该操作权限");
        }
    }

    private static String brief(Throwable e) {
        Throwable cur = e;
        while (cur.getCause() != null && cur.getCause() != cur) {
            cur = cur.getCause();
        }
        String msg = cur.getMessage();
        if (msg == null || msg.trim().isEmpty()) {
            msg = cur.getClass().getSimpleName();
        }
        msg = msg.trim();
        return msg.length() > 500 ? msg.substring(0, 500) : msg;
    }
}
