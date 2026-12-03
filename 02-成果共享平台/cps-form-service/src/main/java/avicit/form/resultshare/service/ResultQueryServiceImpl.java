package avicit.form.resultshare.service;

import avicit.form.resultshare.common.PageResult;
import avicit.form.resultshare.common.ResultQuerySqlBuilder;
import avicit.form.resultshare.common.ResultShareException;
import avicit.form.resultshare.common.SqlIdentifierValidator;
import avicit.form.resultshare.common.base.BaseServiceImpl;
import avicit.form.resultshare.dto.FieldFilter;
import avicit.form.resultshare.dto.FieldTypeEnum;
import avicit.form.resultshare.dto.ResultCategoryResponse;
import avicit.form.resultshare.dto.ResultQueryRequest;
import avicit.form.resultshare.dto.ResultRecordResponse;
import avicit.form.resultshare.dao.ResultAttachmentDao;
import avicit.form.resultshare.dao.ResultFieldDefDao;
import avicit.form.resultshare.dao.ResultFieldValueDao;
import avicit.form.resultshare.dao.ResultRecordDao;
import avicit.form.resultshare.entity.ResultFieldDef;
import avicit.form.resultshare.entity.ResultFieldValue;
import avicit.form.resultshare.entity.ResultRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * {@link IResultQueryService} 实现。
 *
 * <p>行结构严格对齐 §7.2：冗余列 + {@code valuesMap} + {@code attachCount}。
 * 本页字段值与附件计数均**一次批量查回**（{@code RESULT_ID IN (...)}），无 N+1。</p>
 *
 * <p>骨架阶段候选记录一次拉取后在内存完成关键词 / 分类子树 / 动态字段过滤与排序；
 * 校验（{@link ResultQueryFilterGuard}）与执行解耦，后续可下沉为动态 SQL。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
@Service
public class ResultQueryServiceImpl
        extends BaseServiceImpl<ResultRecordDao, ResultRecord>
        implements IResultQueryService {

    @Autowired
    private IResultCategoryService categoryService;

    @Autowired
    private IResultFieldDefService fieldDefService;

    @Autowired
    private ResultFieldValueDao resultFieldValueDao;

    /** 字段定义（"全部成果"场景下筛选条件需要跨分类取类型） */
    @Autowired
    private ResultFieldDefDao fieldDefDao;

    /** 动态 SQL 执行（与 @DS("lcqd") 同源，走 dynamic-datasource 的当前线程数据源） */
    @Autowired
    private DataSource dataSource;

    @Autowired
    private ResultAttachmentDao resultAttachmentDao;

    @Override
    @Transactional(readOnly = true)
    public PageResult<Map<String, Object>> pageDynamic(ResultQueryRequest request) {
        ResultQueryRequest req = request == null ? new ResultQueryRequest() : request;

        // 1) 字段集合：过滤白名单（仅 isFilterable）与排序白名单（全部启用字段）同源派生
        List<ResultFieldDef> enabledDefs = loadEnabledFieldDefs(req.getCategoryId());
        Set<String> filterableKeys = new LinkedHashSet<String>();
        Set<String> enabledKeys = new LinkedHashSet<String>();
        for (ResultFieldDef d : enabledDefs) {
            enabledKeys.add(d.getFieldKey());
            if ("1".equals(d.getIsFilterable())) {
                filterableKeys.add(d.getFieldKey());
            }
        }
        ResultQueryFilterGuard.assertFiltersAllowed(req.getFilters(), filterableKeys);
        // ★ 排序不限定「可筛选」：表头可排序的列（TEXT/NUMBER/DATE/DATETIME/SELECT）都能排
        ResultQueryFilterGuard.assertOrderByAllowed(req.getOrderBy(), enabledKeys);

        // 2) 分类子树（选中父分类时含子分类成果）
        Set<Long> subtree = null;
        if (req.getCategoryId() != null) {
            subtree = new HashSet<Long>(categoryService.subtreeIds(req.getCategoryId()));
            if (subtree.isEmpty()) {
                return new PageResult<Map<String, Object>>(
                        Collections.<Map<String, Object>>emptyList(), 0L,
                        req.getPageNum(), req.getPageSize());
            }
        }

        // 3) 构造查询条件：字段类型决定值列（NUMBER→VALUE_NUM / DATE→VALUE_DATE / 其余→VALUE_TEXT）
        Map<String, String> fieldTypes = toFieldTypes(enabledDefs);
        List<ResultQuerySqlBuilder.SortSpec> defaultSorts = toDefaultSorts(req.getCategoryId(), enabledDefs);
        List<Long> categoryIds = (subtree == null) ? null : new ArrayList<Long>(subtree);
        ResultQuerySqlBuilder.Query q = ResultQuerySqlBuilder.build(req, categoryIds, fieldTypes, defaultSorts);

        JdbcTemplate jdbc = jdbc();

        // 4) 计数（数据库完成过滤，不再全表捞内存）
        Long totalObj = jdbc.queryForObject(q.countSql(), Long.class, q.countArgs());
        long total = totalObj == null ? 0L : totalObj.longValue();
        if (total == 0L) {
            return new PageResult<Map<String, Object>>(
                    Collections.<Map<String, Object>>emptyList(), 0L,
                    req.getPageNum(), req.getPageSize());
        }

        // 5) 分页取主表行：数据库分页，只回传 pageSize 条
        long startRow = req.getOffset();
        long endRow = startRow + req.getPageSize();
        List<ResultRecord> pageRows = jdbc.query(q.pageSql(), RECORD_MAPPER, q.pageArgs(startRow, endRow));

        // 6) 只对当前页回填字段值 / 附件计数（原来是对全部候选回填，这是主要瓶颈之一）
        List<Long> ids = new ArrayList<Long>(pageRows.size());
        for (ResultRecord r : pageRows) {
            ids.add(r.getId());
        }
        Map<Long, Map<String, Object>> valueMap = loadValues(ids);
        Map<Long, Map<String, Object>> attachCounts = loadAttachCounts(ids);
        Map<Long, String> categoryNames = loadCategoryNames();

        // 7) 组装
        List<Map<String, Object>> items = new ArrayList<Map<String, Object>>(pageRows.size());
        for (ResultRecord r : pageRows) {
            items.add(toRow(r, valueMap.get(r.getId()), attachCounts.get(r.getId()),
                    categoryNames.get(r.getCategoryId())));
        }
        return new PageResult<Map<String, Object>>(items, total, req.getPageNum(), req.getPageSize());
    }

    /**
     * 取参与本次查询的启用字段。
     *
     * <p>分类为空（"全部成果"聚合视图）时取全部启用字段；分类存在时按 sortNo 升序。</p>
     */
    private List<ResultFieldDef> loadEnabledFieldDefs(Long categoryId) {
        List<ResultFieldDef> defs = (categoryId != null)
                ? fieldDefService.listEnabledByCategory(categoryId)
                : fieldDefDao.selectList();
        List<ResultFieldDef> out = new ArrayList<ResultFieldDef>();
        if (defs == null) {
            return out;
        }
        for (ResultFieldDef d : defs) {
            if (d == null || d.getFieldKey() == null) {
                continue;
            }
            if (!"ENABLED".equalsIgnoreCase(d.getStatus())) {
                continue;
            }
            out.add(d);
        }
        return out;
    }

    /** 字段键 → 字段类型（决定 EAV 值列与是否多值） */
    private static Map<String, String> toFieldTypes(List<ResultFieldDef> defs) {
        Map<String, String> map = new HashMap<String, String>();
        for (ResultFieldDef d : defs) {
            map.put(d.getFieldKey(), d.getFieldType());
        }
        return map;
    }

    /**
     * 字段配置声明的默认排序（仅在未显式传 orderBy 时由 SQL 构造器使用）。
     *
     * <p>优先级：日期/日期时间 &gt; 下拉单选；同类型多个字段按字段排序号（SORT_NO）先后。
     * 仅在选中具体成果种类时生效——"全部成果"聚合视图不套用单个分类的排序配置。</p>
     */
    private static List<ResultQuerySqlBuilder.SortSpec> toDefaultSorts(Long categoryId,
                                                                       List<ResultFieldDef> defs) {
        List<ResultQuerySqlBuilder.SortSpec> out = new ArrayList<ResultQuerySqlBuilder.SortSpec>();
        if (categoryId == null || defs == null || defs.isEmpty()) {
            return out;
        }
        // 第一优先级：日期 / 日期时间
        for (ResultFieldDef d : defs) {
            if (isDefaultSortType(d, "DATE") || isDefaultSortType(d, "DATETIME")) {
                out.add(toSortSpec(d));
            }
        }
        // 第二优先级：下拉单选
        for (ResultFieldDef d : defs) {
            if (isDefaultSortType(d, "SELECT")) {
                out.add(toSortSpec(d));
            }
        }
        return out;
    }

    private static boolean isDefaultSortType(ResultFieldDef d, String type) {
        return d != null && "1".equals(d.getIsDefaultSort()) && type.equalsIgnoreCase(d.getFieldType());
    }

    private static ResultQuerySqlBuilder.SortSpec toSortSpec(ResultFieldDef d) {
        ResultQuerySqlBuilder.SortSpec s = new ResultQuerySqlBuilder.SortSpec();
        s.setFieldKey(d.getFieldKey());
        s.setFieldType(d.getFieldType());
        s.setDir("DESC".equalsIgnoreCase(d.getDefaultSortDir()) ? "DESC" : "ASC");
        s.setFieldId(d.getId());
        s.setOptionsSource(d.getOptionsSource());
        s.setDictCode(d.getDictCode());
        return s;
    }

    /** 主表行映射（日期列在 SQL 里已 TO_CHAR 成字符串） */
    private static final RowMapper<ResultRecord> RECORD_MAPPER = new RowMapper<ResultRecord>() {
        @Override
        public ResultRecord mapRow(ResultSet rs, int rowNum) throws SQLException {
            ResultRecord r = new ResultRecord();
            r.setId(getLong(rs, "ID"));
            r.setCategoryId(getLong(rs, "CATEGORY_ID"));
            r.setCategoryCode(rs.getString("CATEGORY_CODE"));
            r.setResultCode(rs.getString("RESULT_CODE"));
            r.setResultName(rs.getString("RESULT_NAME"));
            r.setYearNo(rs.getString("YEAR_NO"));
            r.setOwnerUser(rs.getString("OWNER_USER"));
            r.setOwnerOrg(rs.getString("OWNER_ORG"));
            r.setTagsText(rs.getString("TAGS_TEXT"));
            r.setSearchText(rs.getString("SEARCH_TEXT"));
            r.setStatus(rs.getString("STATUS"));
            r.setDelFlag(rs.getString("DEL_FLAG"));
            r.setExternalId(rs.getString("EXTERNAL_ID"));
            r.setExternalHash(rs.getString("EXTERNAL_HASH"));
            r.setPublishTime(rs.getString("PUBLISH_TIME"));
            r.setSyncTime(rs.getString("SYNC_TIME"));
            r.setCreateTime(rs.getString("CREATE_TIME"));
            r.setUpdateTime(rs.getString("UPDATE_TIME"));
            r.setCreateBy(rs.getString("CREATE_BY"));
            r.setUpdateBy(rs.getString("UPDATE_BY"));
            return r;
        }
    };

    private static Long getLong(ResultSet rs, String column) throws SQLException {
        long v = rs.getLong(column);
        return rs.wasNull() ? null : Long.valueOf(v);
    }

    private JdbcTemplate jdbc() {
        return new JdbcTemplate(dataSource);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Map<String, Object>> search(ResultQueryRequest request) {
        ResultQueryRequest req = request == null ? new ResultQueryRequest() : request;
        req.setCategoryId(null);
        req.setPublishedOnly(Boolean.TRUE);
        return pageDynamic(req);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Map<String, Object>> aggregate(ResultQueryRequest request) {
        ResultQueryRequest req = request == null ? new ResultQueryRequest() : request;
        req.setCategoryId(null);
        return pageDynamic(req);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> fieldValues(Long categoryId, String fieldKey) {
        if (fieldKey == null || fieldKey.trim().isEmpty()) {
            throw new ResultShareException("字段不可筛选或不在白名单: 空值");
        }
        String key = fieldKey.trim();
        Set<String> allowed = fieldDefService.filterableKeys(categoryId);
        if (!allowed.contains(key)) {
            throw new ResultShareException("字段不可筛选或不在白名单: " + key);
        }
        SqlIdentifierValidator.validate(key);
        Set<String> distinct = new LinkedHashSet<String>();
        for (ResultFieldValue v : resultFieldValueDao.selectList()) {
            if (categoryId != null && !categoryId.equals(v.getCategoryId())) {
                continue;
            }
            if (!key.equals(v.getFieldKey())) {
                continue;
            }
            if (v.getValueText() != null && !v.getValueText().trim().isEmpty()) {
                distinct.add(v.getValueText().trim());
            }
        }
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>(distinct.size());
        for (String s : distinct) {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("value", s);
            m.put("label", s);
            out.add(m);
        }
        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public ResultRecordResponse detail(Long id) {
        ResultRecord record = baseMapper.selectById(id);
        if (record == null) {
            return null;
        }
        ResultRecordResponse resp = ResultRecordResponse.from(record);
        Map<String, Object> values = loadValues(Collections.singletonList(id)).get(id);
        if (values != null) {
            resp.setValues(values);
        }
        return resp;
    }

    // ==================== 内部辅助 ====================

    private Map<Long, String> loadCategoryNames() {
        Map<Long, String> map = new HashMap<Long, String>();
        for (ResultCategoryResponse c : categoryService.listAll()) {
            map.put(c.getId(), c.getCategoryName());
        }
        return map;
    }

    @SuppressWarnings("unchecked")
    private Map<Long, Map<String, Object>> loadValues(List<Long> ids) {
        Map<Long, Map<String, Object>> out = new HashMap<Long, Map<String, Object>>();
        if (ids == null || ids.isEmpty()) {
            return out;
        }
        List<ResultFieldValue> values = resultFieldValueDao.selectByResultIds(ids);
        if (values == null) {
            return out;
        }
        for (ResultFieldValue v : values) {
            if (v == null || v.getResultId() == null || v.getFieldKey() == null) {
                continue;
            }
            Map<String, Object> row = out.get(v.getResultId());
            if (row == null) {
                row = new LinkedHashMap<String, Object>();
                out.put(v.getResultId(), row);
            }
            String key = v.getFieldKey();
            if (isMultiValue(v.getFieldType())) {
                Object cur = row.get(key);
                List<Object> list;
                if (cur instanceof List) {
                    list = (List<Object>) cur;
                } else {
                    list = new ArrayList<Object>();
                    row.put(key, list);
                }
                list.add(displayValue(v));
            } else if (!row.containsKey(key)) {
                row.put(key, displayValue(v));
            }
        }
        return out;
    }

    private Map<Long, Map<String, Object>> loadAttachCounts(List<Long> ids) {
        Map<Long, Map<String, Object>> out = new HashMap<Long, Map<String, Object>>();
        if (ids == null || ids.isEmpty()) {
            return out;
        }
        List<Map<String, Object>> rows = resultAttachmentDao.countByResultIds(ids);
        if (rows == null) {
            return out;
        }
        for (Map<String, Object> row : rows) {
            Object ridObj = row.get("resultId");
            Object keyObj = row.get("fieldKey");
            Object cntObj = row.get("cnt");
            if (ridObj == null || keyObj == null) {
                continue;
            }
            Long rid = ridObj instanceof Number ? ((Number) ridObj).longValue()
                    : Long.valueOf(String.valueOf(ridObj));
            int cnt = cntObj instanceof Number ? ((Number) cntObj).intValue() : 0;
            Map<String, Object> byField = out.get(rid);
            if (byField == null) {
                byField = new LinkedHashMap<String, Object>();
                out.put(rid, byField);
            }
            byField.put(String.valueOf(keyObj), cnt);
        }
        return out;
    }

    private static boolean isMultiValue(String fieldType) {
        return FieldTypeEnum.isValid(fieldType) && FieldTypeEnum.of(fieldType).isMultiValue();
    }

    private static Object displayValue(ResultFieldValue v) {
        if (v.getValueText() != null) {
            return v.getValueText();
        }
        if (v.getValueNum() != null) {
            return v.getValueNum();
        }
        return v.getValueDate();
    }

    /**
     * 组装单行（严格对齐 §7.2）：冗余列 + {@code attachCount} + {@code valuesMap}。
     */
    private Map<String, Object> toRow(ResultRecord r, Map<String, Object> valueMap,
                                      Map<String, Object> attachCount, String categoryName) {
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("id", r.getId());
        row.put("categoryId", r.getCategoryId());
        row.put("categoryCode", r.getCategoryCode());
        row.put("categoryName", categoryName);
        row.put("resultCode", r.getResultCode());
        row.put("resultName", r.getResultName());
        row.put("yearNo", r.getYearNo());
        row.put("ownerUser", r.getOwnerUser());
        row.put("ownerOrg", r.getOwnerOrg());
        row.put("status", r.getStatus());
        row.put("updateTime", r.getUpdateTime());
        row.put("attachCount", attachCount == null ? new LinkedHashMap<String, Object>() : attachCount);
        row.put("valuesMap", valueMap == null ? new LinkedHashMap<String, Object>() : valueMap);
        return row;
    }
}
