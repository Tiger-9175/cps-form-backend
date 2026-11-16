package avicit.form.resultshare.service;

import avicit.form.resultshare.common.PageQuery;
import avicit.form.resultshare.common.PageResult;
import avicit.form.resultshare.common.RequestContext;
import avicit.form.resultshare.common.ResultShareException;
import avicit.form.resultshare.common.SimpleXlsxWriter;
import avicit.form.resultshare.common.base.BaseServiceImpl;
import avicit.form.resultshare.dto.FieldTypeEnum;
import avicit.form.resultshare.dto.ResultAttachmentResponse;
import avicit.form.resultshare.dto.ResultFieldDefResponse;
import avicit.form.resultshare.dto.ResultQueryRequest;
import avicit.form.resultshare.dto.ResultRecordCreateRequest;
import avicit.form.resultshare.dto.ResultRecordResponse;
import avicit.form.resultshare.dto.ResultRecordUpdateRequest;
import avicit.form.resultshare.dao.ResultFieldValueDao;
import avicit.form.resultshare.dao.ResultRecordDao;
import avicit.form.resultshare.entity.ResultCategory;
import avicit.form.resultshare.entity.ResultFieldDef;
import avicit.form.resultshare.entity.ResultFieldValue;
import avicit.form.resultshare.entity.ResultRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * {@link IResultRecordService} 实现。
 *
 * <p>保存成果时在同一事务内完成：主表冗余列 / {@code SEARCH_TEXT} / {@code TAGS_TEXT} 重算 +
 * EAV 值写入。冗余列由"字段语义标签"隐式推导（对齐 §3.1 / §12.1）：</p>
 * <ul>
 *   <li>{@code RESULT_CODE} ← 名称以「编号」结尾且 sortNo 最小的字段；</li>
 *   <li>{@code RESULT_NAME} ← 名称以「名称」结尾且 sortNo 最小的字段（"成果名称"/"论文名称" 优先于"期刊名称"）；</li>
 *   <li>{@code YEAR_NO} ← 名称含「年度/年份」；{@code OWNER_USER} ← 含「负责人/作者」；{@code OWNER_ORG} ← 含「主承单位/单位」；</li>
 *   <li>{@code TAGS_TEXT} ← {@code TAGS} 类型字段；{@code SEARCH_TEXT} ← 所有 {@code is_searchable} 字段。</li>
 * </ul>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
@Service
public class ResultRecordServiceImpl
        extends BaseServiceImpl<ResultRecordDao, ResultRecord>
        implements IResultRecordService {

    private static final String TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";
    private static final int EXPORT_MAX_ROWS = 10000;
    private static final int EXPORT_PAGE_SIZE = 200;

    /** 批量状态变更上限（与前端一页 100 条留余量） */
    private static final int MAX_BATCH_STATUS = 500;

    @Autowired
    private IResultCategoryService categoryService;

    @Autowired
    private IResultFieldDefService fieldDefService;

    @Autowired
    private IResultAttachmentService attachmentService;

    @Autowired
    private IResultOperationLogService operationLogService;

    @Autowired
    private ResultFieldValueDao resultFieldValueDao;

    @Autowired
    private ResultSearchTextBuilder searchTextBuilder;

    /** 状态变化后让概览快照失效（避免"发布了但概览还是旧数字"） */
    @Autowired
    private ResultCockpitService cockpitService;

    @Autowired
    private IResultQueryService queryService;

    // ==================== 写 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResultRecordResponse create(ResultRecordCreateRequest request) {
        if (request == null) {
            throw new ResultShareException("请求不能为空");
        }
        if (request.getCategoryId() == null) {
            throw new ResultShareException("记录不存在");
        }
        ResultCategory category = categoryService.getById(request.getCategoryId());
        if (category == null) {
            throw new ResultShareException("记录不存在");
        }
        if (!"1".equals(category.getCanHoldData())) {
            throw new ResultShareException("该分类不可挂成果");
        }
        if (!RequestContext.isAdmin() && !"1".equals(category.getAllowUserCreate())) {
            throw new ResultShareException("您没有该操作权限");
        }

        List<ResultFieldDef> defs = fieldDefService.listEnabledByCategory(request.getCategoryId());
        Map<String, Object> values = resolveValues(defs, request.getValues());
        // 采集字段不允许在新增时人工赋值（值只能由数据同步写入），静默剔除
        stripSyncFields(defs, values, null);
        validateRequired(defs, values);

        String operator = request.getOperator() != null ? request.getOperator() : RequestContext.currentOperator();
        ResultRecord record = request.toEntity();
        record.setCreateBy(operator);
        record.setUpdateBy(operator);
        if (isBlank(record.getStatus())) {
            record.setStatus("DRAFT");
        }
        record.setCategoryCode(category.getCategoryCode());
        if ("PUBLISHED".equalsIgnoreCase(record.getStatus())) {
            record.setPublishTime(now());
        }
        deriveRedundant(record, defs, values);
        record.setTagsText(searchTextBuilder.buildTagsText(defs, values));
        record.setSearchText(searchTextBuilder.buildSearchText(defs, values));
        baseMapper.insert(record);

        saveValues(record.getId(), record.getCategoryId(), defs, values, operator);
        operationLogService.log("RESULT_CREATE", "RESULT", record.getId(), record.getResultName(), null, null);

        ResultRecordResponse resp = ResultRecordResponse.from(record);
        resp.setValues(pickStoredValues(defs, values));
        return resp;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean update(Long id, ResultRecordUpdateRequest request) {
        ResultRecord record = baseMapper.selectById(id);
        if (record == null || "1".equals(record.getDelFlag())) {
            throw new ResultShareException("记录不存在");
        }
        if (request == null) {
            throw new ResultShareException("请求不能为空");
        }
        ResultCategory category = categoryService.getById(record.getCategoryId());
        if (!RequestContext.isAdmin() && category != null && !"1".equals(category.getAllowUserCreate())) {
            throw new ResultShareException("您没有该操作权限");
        }
        List<ResultFieldDef> defs = fieldDefService.listEnabledByCategory(record.getCategoryId());
        Map<String, Object> provided = resolveValues(defs, request.getValues());
        // ① 丢弃 defs 之外的键：否则"deleteValuesByKeys 删了、saveValues 只遍历 defs 不写回"会丢值
        retainKnownKeys(defs, provided);

        Map<String, Object> current = loadValueMap(id);
        // ② 采集字段只读：值有变化则报错，原样回传则剔除（避免"先删后写"用陈旧值覆盖同步结果）
        stripSyncFields(defs, provided, current);

        Map<String, Object> merged = new LinkedHashMap<String, Object>(current);
        merged.putAll(provided);
        validateRequired(defs, merged);

        String operator = request.getOperator() != null ? request.getOperator() : RequestContext.currentOperator();
        List<String> keys = new ArrayList<String>(provided.keySet());
        deleteValuesByKeys(id, keys);
        saveValues(id, record.getCategoryId(), defs, provided, operator);

        if (request.getStatus() != null) {
            if ("PUBLISHED".equalsIgnoreCase(request.getStatus())
                    && !"PUBLISHED".equalsIgnoreCase(record.getStatus())
                    && record.getPublishTime() == null) {
                record.setPublishTime(now());
            }
            record.setStatus(request.getStatus());
        }
        record.setUpdateBy(operator);
        deriveRedundant(record, defs, merged);
        record.setTagsText(searchTextBuilder.buildTagsText(defs, merged));
        record.setSearchText(searchTextBuilder.buildSearchText(defs, merged));
        boolean ok = baseMapper.updateById(record) > 0;
        if (ok) {
            operationLogService.log("RESULT_UPDATE", "RESULT", id, record.getResultName(), null, null);
        }
        return ok;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean softDelete(Long id) {
        ResultRecord record = baseMapper.selectById(id);
        if (record == null || "1".equals(record.getDelFlag())) {
            throw new ResultShareException("记录不存在");
        }
        record.setDelFlag("1");
        record.setUpdateBy(RequestContext.currentOperator());
        boolean ok = baseMapper.updateById(record) > 0;
        if (ok) {
            operationLogService.log("RESULT_DELETE", "RESULT", id, record.getResultName(), null, null);
        }
        return ok;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean restore(Long id) {
        ResultRecord record = baseMapper.selectById(id);
        if (record == null) {
            throw new ResultShareException("记录不存在");
        }
        record.setDelFlag("0");
        record.setUpdateBy(RequestContext.currentOperator());
        boolean ok = baseMapper.updateById(record) > 0;
        if (ok) {
            operationLogService.log("RESULT_RESTORE", "RESULT", id, record.getResultName(), null, null);
        }
        return ok;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean changeStatus(Long id, String status) {
        String target = normalizeStatus(status);
        requireAdmin();
        ResultRecord record = baseMapper.selectById(id);
        if (record == null || "1".equals(record.getDelFlag())) {
            throw new ResultShareException("记录不存在");
        }
        String before = record.getStatus();
        if (target.equalsIgnoreCase(before)) {
            return true;
        }
        int affected = baseMapper.updateStatus(id, target, RequestContext.currentOperator());
        if (affected > 0) {
            operationLogService.log("RESULT_STATUS", "RESULT", id, record.getResultName(), before, target);
            // ★ 状态变化会改变概览口径（待发布数 / 总量），让快照失效
            cockpitService.invalidate();
        }
        return affected > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int changeStatusBatch(List<Long> ids, String status) {
        String target = normalizeStatus(status);
        requireAdmin();
        if (ids == null || ids.isEmpty()) {
            throw new ResultShareException("请先勾选要操作的成果");
        }
        if (ids.size() > MAX_BATCH_STATUS) {
            throw new ResultShareException("单次最多批量操作 " + MAX_BATCH_STATUS + " 条，请分批处理");
        }
        String operator = RequestContext.currentOperator();
        int affected = 0;
        for (Long id : ids) {
            if (id == null) {
                continue;
            }
            ResultRecord record = baseMapper.selectById(id);
            if (record == null || "1".equals(record.getDelFlag())) {
                continue; // 已删除的跳过，不阻断整批
            }
            if (target.equalsIgnoreCase(record.getStatus())) {
                continue; // 已是目标状态
            }
            if (baseMapper.updateStatus(id, target, operator) > 0) {
                affected++;
            }
        }
        if (affected > 0) {
            operationLogService.log("RESULT_STATUS_BATCH", "RESULT", null,
                    "批量" + statusText(target) + " " + affected + " 条", null, target);
            cockpitService.invalidate();
        }
        return affected;
    }

    /** 校验并归一化目标状态 */
    private static String normalizeStatus(String status) {
        String target = status == null ? "" : status.trim().toUpperCase();
        if (!"DRAFT".equals(target) && !"PUBLISHED".equals(target) && !"UNPUBLISHED".equals(target)) {
            throw new ResultShareException("不支持的成果状态: " + status);
        }
        return target;
    }

    private static String statusText(String target) {
        if ("PUBLISHED".equals(target)) {
            return "发布";
        }
        if ("UNPUBLISHED".equals(target)) {
            return "下架";
        }
        return "转草稿";
    }

    private static void requireAdmin() {
        if (!RequestContext.isAdmin()) {
            throw new ResultShareException("您没有该操作权限");
        }
    }

    // ==================== 读 ====================

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> detail(Long id) {
        ResultRecord record = baseMapper.selectById(id);
        if (record == null) {
            return null;
        }
        List<ResultFieldDef> defs = fieldDefService.listEnabledByCategory(record.getCategoryId());
        ResultCategory category = categoryService.getById(record.getCategoryId());

        Map<String, Object> out = new LinkedHashMap<String, Object>();
        out.put("id", record.getId());
        out.put("categoryId", record.getCategoryId());
        out.put("categoryCode", record.getCategoryCode());
        out.put("categoryName", category == null ? null : category.getCategoryName());
        out.put("resultCode", record.getResultCode());
        out.put("resultName", record.getResultName());
        out.put("yearNo", record.getYearNo());
        out.put("ownerUser", record.getOwnerUser());
        out.put("ownerOrg", record.getOwnerOrg());
        out.put("tagsText", record.getTagsText());
        out.put("status", record.getStatus());
        out.put("delFlag", record.getDelFlag());
        out.put("publishTime", record.getPublishTime());
        out.put("createTime", record.getCreateTime());
        out.put("updateTime", record.getUpdateTime());

        List<ResultFieldDefResponse> fields = new ArrayList<ResultFieldDefResponse>();
        for (ResultFieldDef def : defs) {
            fields.add(ResultFieldDefResponse.from(def));
        }
        out.put("fields", fields);
        out.put("valuesMap", loadValueMap(id));
        out.put("attachGroups", buildAttachGroups(defs, id));
        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Map<String, Object>> recycle(PageQuery pageQuery) {
        PageQuery pq = pageQuery == null ? new PageQuery() : pageQuery;
        List<ResultRecord> deleted = new ArrayList<ResultRecord>();
        for (ResultRecord r : baseMapper.selectList()) {
            if ("1".equals(r.getDelFlag())) {
                deleted.add(r);
            }
        }
        Collections.sort(deleted, new Comparator<ResultRecord>() {
            @Override
            public int compare(ResultRecord a, ResultRecord b) {
                long ia = a.getId() == null ? 0L : a.getId();
                long ib = b.getId() == null ? 0L : b.getId();
                return Long.compare(ib, ia);
            }
        });
        Map<Long, String> names = new HashMap<Long, String>();
        for (ResultRecord r : deleted) {
            if (r.getCategoryId() != null && !names.containsKey(r.getCategoryId())) {
                ResultCategory c = categoryService.getById(r.getCategoryId());
                names.put(r.getCategoryId(), c == null ? null : c.getCategoryName());
            }
        }
        int from = Math.min(pq.getOffset(), deleted.size());
        int to = Math.min(from + pq.getPageSize(), deleted.size());
        List<Map<String, Object>> items = new ArrayList<Map<String, Object>>(Math.max(to - from, 0));
        for (int i = from; i < to; i++) {
            ResultRecord r = deleted.get(i);
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("id", r.getId());
            row.put("categoryId", r.getCategoryId());
            row.put("categoryCode", r.getCategoryCode());
            row.put("categoryName", names.get(r.getCategoryId()));
            row.put("resultCode", r.getResultCode());
            row.put("resultName", r.getResultName());
            row.put("yearNo", r.getYearNo());
            row.put("ownerUser", r.getOwnerUser());
            row.put("ownerOrg", r.getOwnerOrg());
            row.put("status", r.getStatus());
            row.put("updateTime", r.getUpdateTime());
            items.add(row);
        }
        return new PageResult<Map<String, Object>>(items, deleted.size(), pq.getPageNum(), pq.getPageSize());
    }

    @Override
    @Transactional(readOnly = true)
    public void export(ResultQueryRequest request, OutputStream out) {
        ResultQueryRequest req = request == null ? new ResultQueryRequest() : request;
        List<ResultFieldDef> defs = req.getCategoryId() != null
                ? fieldDefService.listEnabledByCategory(req.getCategoryId())
                : Collections.<ResultFieldDef>emptyList();

        List<String> headers = new ArrayList<String>(Arrays.asList(
                "成果编号", "成果名称", "年度", "负责人", "主承单位", "状态", "更新时间"));
        List<ResultFieldDef> exportFields = new ArrayList<ResultFieldDef>();
        for (ResultFieldDef def : defs) {
            if (def == null || def.getFieldKey() == null) {
                continue;
            }
            if (isAttachment(def)) {
                continue;
            }
            if (!"1".equals(def.getShowInList())) {
                continue;
            }
            exportFields.add(def);
            headers.add(def.getFieldName());
        }

        List<List<String>> rows = new ArrayList<List<String>>();
        int pageNum = 1;
        while (rows.size() < EXPORT_MAX_ROWS) {
            req.setPageNum(pageNum);
            req.setPageSize(EXPORT_PAGE_SIZE);
            PageResult<Map<String, Object>> page = queryService.pageDynamic(req);
            List<Map<String, Object>> items = page.getItems();
            if (items == null || items.isEmpty()) {
                break;
            }
            for (Map<String, Object> item : items) {
                if (rows.size() >= EXPORT_MAX_ROWS) {
                    break;
                }
                rows.add(toExportRow(item, exportFields));
            }
            if (items.size() < EXPORT_PAGE_SIZE) {
                break;
            }
            pageNum++;
        }

        try {
            SimpleXlsxWriter.write(out, "成果列表", headers, rows);
        } catch (IOException e) {
            throw new ResultShareException("导出失败: " + e.getMessage());
        }
    }

    // ==================== 内部辅助 ====================

    private List<String> toExportRow(Map<String, Object> item, List<ResultFieldDef> exportFields) {
        List<String> cells = new ArrayList<String>();
        cells.add(str(item.get("resultCode")));
        cells.add(str(item.get("resultName")));
        cells.add(str(item.get("yearNo")));
        cells.add(str(item.get("ownerUser")));
        cells.add(str(item.get("ownerOrg")));
        cells.add(str(item.get("status")));
        cells.add(str(item.get("updateTime")));
        Object valuesObj = item.get("valuesMap");
        @SuppressWarnings("unchecked")
        Map<String, Object> valuesMap = valuesObj instanceof Map
                ? (Map<String, Object>) valuesObj : Collections.<String, Object>emptyMap();
        for (ResultFieldDef def : exportFields) {
            cells.add(joinValue(valuesMap.get(def.getFieldKey())));
        }
        return cells;
    }

    private static String joinValue(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Iterable) {
            StringBuilder sb = new StringBuilder();
            for (Object o : (Iterable<?>) value) {
                if (o == null) {
                    continue;
                }
                if (sb.length() > 0) {
                    sb.append("、");
                }
                sb.append(String.valueOf(o));
            }
            return sb.toString();
        }
        return String.valueOf(value);
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private Map<String, Object> resolveValues(List<ResultFieldDef> defs, Map<String, String> raw) {
        Map<String, Object> out = new LinkedHashMap<String, Object>();
        if (raw == null || raw.isEmpty()) {
            return out;
        }
        Map<String, ResultFieldDef> byKey = new HashMap<String, ResultFieldDef>();
        for (ResultFieldDef d : defs) {
            byKey.put(d.getFieldKey(), d);
        }
        for (Map.Entry<String, String> e : raw.entrySet()) {
            String key = e.getKey();
            if (key == null) {
                continue;
            }
            ResultFieldDef def = byKey.get(key);
            if (def != null && isAttachment(def)) {
                continue; // 附件槽位不入值表
            }
            boolean multi = def != null && isMulti(def);
            if (multi) {
                out.put(key, splitMulti(e.getValue()));
            } else {
                out.put(key, e.getValue());
            }
        }
        return out;
    }

    private static List<String> splitMulti(String raw) {
        List<String> parts = new ArrayList<String>();
        if (raw == null) {
            return parts;
        }
        // 含顿号「、」：与批量导入解析器 ResultImportParser.MULTI_SPLIT 端到端一致（09 设计 §3.2）
        for (String piece : raw.split("[,，;；、]")) {
            String s = piece.trim();
            if (!s.isEmpty()) {
                parts.add(s);
            }
        }
        return parts;
    }

    private void validateRequired(List<ResultFieldDef> defs, Map<String, Object> values) {
        for (ResultFieldDef def : defs) {
            if (!"1".equals(def.getIsRequired()) || isAttachment(def)) {
                continue;
            }
            Object v = values.get(def.getFieldKey());
            if (isEmpty(v)) {
                throw new ResultShareException("必填字段为空: " + def.getFieldName());
            }
        }
    }

    private static boolean isEmpty(Object v) {
        if (v == null) {
            return true;
        }
        if (v instanceof Iterable) {
            for (Object o : (Iterable<?>) v) {
                if (o != null && !String.valueOf(o).trim().isEmpty()) {
                    return false;
                }
            }
            return true;
        }
        return String.valueOf(v).trim().isEmpty();
    }

    private void saveValues(Long resultId, Long categoryId, List<ResultFieldDef> defs,
                            Map<String, Object> values, String operator) {
        for (ResultFieldDef def : defs) {
            if (isAttachment(def)) {
                continue;
            }
            Object v = values.get(def.getFieldKey());
            if (v == null) {
                continue;
            }
            List<String> parts = new ArrayList<String>();
            if (v instanceof Iterable) {
                for (Object o : (Iterable<?>) v) {
                    if (o != null) {
                        parts.add(String.valueOf(o));
                    }
                }
            } else {
                parts.add(String.valueOf(v));
            }
            long sortNo = 1L;
            for (String p : parts) {
                String s = p == null ? "" : p.trim();
                if (s.isEmpty()) {
                    continue;
                }
                ResultFieldValue row = new ResultFieldValue();
                row.setResultId(resultId);
                row.setCategoryId(categoryId);
                row.setFieldKey(def.getFieldKey());
                row.setFieldType(def.getFieldType());
                row.setValueText(s);
                row.setSortNo(sortNo++);
                applyTypedValue(row, def.getFieldType(), s);
                resultFieldValueDao.insert(row);
            }
        }
    }

    private static void applyTypedValue(ResultFieldValue row, String fieldType, String value) {
        if (fieldType == null) {
            return;
        }
        if (FieldTypeEnum.NUMBER.getCode().equalsIgnoreCase(fieldType)) {
            try {
                row.setValueNum(new BigDecimal(value));
            } catch (NumberFormatException ignore) {
                // 非数值则仅留文本
            }
        } else if (FieldTypeEnum.DATE.getCode().equalsIgnoreCase(fieldType)
                || FieldTypeEnum.DATETIME.getCode().equalsIgnoreCase(fieldType)) {
            row.setValueDate(value);
        }
    }

    private void deleteValuesByKeys(Long resultId, List<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return;
        }
        List<ResultFieldValue> all = resultFieldValueDao.selectByResultIds(Collections.singletonList(resultId));
        for (ResultFieldValue v : all) {
            if (v.getId() != null && keys.contains(v.getFieldKey())) {
                resultFieldValueDao.deleteById(v.getId());
            }
        }
    }

    private Map<String, Object> loadValueMap(Long resultId) {
        Map<String, Object> out = new LinkedHashMap<String, Object>();
        List<ResultFieldValue> values = resultFieldValueDao.selectByResultIds(Collections.singletonList(resultId));
        if (values == null) {
            return out;
        }
        for (ResultFieldValue v : values) {
            if (v.getFieldKey() == null) {
                continue;
            }
            Object display = v.getValueText() != null ? v.getValueText()
                    : (v.getValueNum() != null ? v.getValueNum() : v.getValueDate());
            if (isMultiType(v.getFieldType())) {
                Object cur = out.get(v.getFieldKey());
                List<Object> list;
                if (cur instanceof List) {
                    @SuppressWarnings("unchecked")
                    List<Object> casted = (List<Object>) cur;
                    list = casted;
                } else {
                    list = new ArrayList<Object>();
                    out.put(v.getFieldKey(), list);
                }
                list.add(display);
            } else if (!out.containsKey(v.getFieldKey())) {
                out.put(v.getFieldKey(), display);
            }
        }
        return out;
    }

    private List<Map<String, Object>> buildAttachGroups(List<ResultFieldDef> defs, Long resultId) {
        List<ResultAttachmentResponse> all = attachmentService.listByResult(resultId);
        Map<String, List<ResultAttachmentResponse>> byKey = new HashMap<String, List<ResultAttachmentResponse>>();
        for (ResultAttachmentResponse att : all) {
            String key = att.getFieldKey();
            List<ResultAttachmentResponse> list = byKey.get(key);
            if (list == null) {
                list = new ArrayList<ResultAttachmentResponse>();
                byKey.put(key, list);
            }
            list.add(att);
        }
        List<Map<String, Object>> groups = new ArrayList<Map<String, Object>>();
        for (ResultFieldDef def : defs) {
            if (!isAttachment(def)) {
                continue;
            }
            Map<String, Object> g = new LinkedHashMap<String, Object>();
            g.put("fieldKey", def.getFieldKey());
            g.put("materialName", def.getFieldName());
            List<ResultAttachmentResponse> list = byKey.get(def.getFieldKey());
            g.put("attachments", list == null ? new ArrayList<ResultAttachmentResponse>() : list);
            groups.add(g);
        }
        return groups;
    }

    private void deriveRedundant(ResultRecord record, List<ResultFieldDef> defs, Map<String, Object> values) {
        record.setResultCode(pickBySuffix(defs, values, "编号"));
        record.setResultName(pickBySuffix(defs, values, "名称"));
        record.setYearNo(pickByKeywords(defs, values, new String[]{"年度", "年份"}));
        record.setOwnerUser(pickByKeywords(defs, values, new String[]{"负责人", "作者"}));
        record.setOwnerOrg(pickByKeywords(defs, values, new String[]{"主承单位", "单位"}));
    }

    private String pickBySuffix(List<ResultFieldDef> defs, Map<String, Object> values, String suffix) {
        for (ResultFieldDef def : defs) {
            if (def.getFieldName() != null && def.getFieldName().endsWith(suffix) && !isAttachment(def)) {
                String v = firstValue(values.get(def.getFieldKey()));
                if (v != null && !v.isEmpty()) {
                    return v;
                }
            }
        }
        return null;
    }

    private String pickByKeywords(List<ResultFieldDef> defs, Map<String, Object> values, String[] keywords) {
        for (ResultFieldDef def : defs) {
            if (isAttachment(def) || def.getFieldName() == null) {
                continue;
            }
            for (String kw : keywords) {
                if (def.getFieldName().contains(kw)) {
                    String v = firstValue(values.get(def.getFieldKey()));
                    if (v != null && !v.isEmpty()) {
                        return v;
                    }
                    break;
                }
            }
        }
        return null;
    }

    private static String firstValue(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Iterable) {
            for (Object o : (Iterable<?>) v) {
                if (o != null) {
                    String s = String.valueOf(o).trim();
                    if (!s.isEmpty()) {
                        return s;
                    }
                }
            }
            return null;
        }
        return String.valueOf(v).trim();
    }

    private Map<String, Object> pickStoredValues(List<ResultFieldDef> defs, Map<String, Object> values) {
        Map<String, Object> out = new LinkedHashMap<String, Object>();
        for (ResultFieldDef def : defs) {
            if (isAttachment(def)) {
                continue;
            }
            if (values.containsKey(def.getFieldKey())) {
                out.put(def.getFieldKey(), values.get(def.getFieldKey()));
            }
        }
        return out;
    }

    /**
     * 只保留字段定义中存在的键。
     *
     * <p>编辑链路是"先按提交的键删除旧值，再遍历 defs 写回"，若提交了 {@code defs} 之外的键
     * （字段已停用、或前端传了脏键），会"删掉但写不回"，造成值丢失。</p>
     */
    private static void retainKnownKeys(List<ResultFieldDef> defs, Map<String, Object> values) {
        if (values == null || values.isEmpty() || defs == null) {
            return;
        }
        Set<String> known = new HashSet<String>();
        for (ResultFieldDef d : defs) {
            if (d.getFieldKey() != null) {
                known.add(d.getFieldKey());
            }
        }
        values.keySet().retainAll(known);
    }

    /**
     * 处理「数据同步维护」字段（{@code SOURCE_TYPE='1'}）的提交值。
     *
     * <ul>
     *   <li>{@code current == null}（新增场景）：直接剔除，采集字段的值只能由同步写入；</li>
     *   <li>编辑场景：提交值与库中值一致（前端原样回传）则剔除；不一致则拒绝，明确告知不可修改。</li>
     * </ul>
     *
     * <p>剔除而不是忽略很关键：编辑链路"先删后写"，若只忽略不剔除，删除仍会执行，
     * 且会用打开表单那一刻的陈旧值覆盖期间同步进来的新值。</p>
     *
     * @param defs     字段定义
     * @param provided 已解析的提交值（就地修改）
     * @param current  库中现值（新增场景传 null）
     */
    private void stripSyncFields(List<ResultFieldDef> defs, Map<String, Object> provided,
                                 Map<String, Object> current) {
        if (defs == null || provided == null || provided.isEmpty()) {
            return;
        }
        List<String> toRemove = new ArrayList<String>();
        for (ResultFieldDef def : defs) {
            if (def == null || def.getFieldKey() == null) {
                continue;
            }
            if (!"1".equals(def.getSourceType())) {
                continue;
            }
            String key = def.getFieldKey();
            if (!provided.containsKey(key)) {
                continue;
            }
            if (current != null && !sameValue(provided.get(key), current.get(key))) {
                throw new ResultShareException("该字段由数据同步维护，不可修改：" + def.getFieldName());
            }
            toRemove.add(key);
        }
        for (String key : toRemove) {
            provided.remove(key);
        }
    }

    /** 值比对：null 与空串等价，集合按逗号拼接后比对 */
    private static boolean sameValue(Object a, Object b) {
        return normalizeValue(a).equals(normalizeValue(b));
    }

    private static String normalizeValue(Object v) {
        if (v == null) {
            return "";
        }
        if (v instanceof Iterable) {
            StringBuilder sb = new StringBuilder();
            for (Object o : (Iterable<?>) v) {
                if (o == null) {
                    continue;
                }
                String s = String.valueOf(o).trim();
                if (s.isEmpty()) {
                    continue;
                }
                if (sb.length() > 0) {
                    sb.append(',');
                }
                sb.append(s);
            }
            return sb.toString();
        }
        return String.valueOf(v).trim();
    }

    private static boolean isAttachment(ResultFieldDef def) {
        return def.getFieldType() != null && FieldTypeEnum.isValid(def.getFieldType())
                && FieldTypeEnum.of(def.getFieldType()).isAttachment();
    }

    private static boolean isMulti(ResultFieldDef def) {
        return def.getFieldType() != null && FieldTypeEnum.isValid(def.getFieldType())
                && FieldTypeEnum.of(def.getFieldType()).isMultiValue();
    }

    private static boolean isMultiType(String fieldType) {
        return fieldType != null && FieldTypeEnum.isValid(fieldType)
                && FieldTypeEnum.of(fieldType).isMultiValue();
    }

    private static String now() {
        return new SimpleDateFormat(TIME_PATTERN).format(new Date());
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
