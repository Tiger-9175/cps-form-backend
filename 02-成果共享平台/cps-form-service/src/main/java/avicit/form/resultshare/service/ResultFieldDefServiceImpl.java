package avicit.form.resultshare.service;

import avicit.form.resultshare.common.ResultShareException;
import avicit.form.resultshare.common.base.BaseServiceImpl;
import avicit.form.resultshare.dto.FieldTypeEnum;
import avicit.form.resultshare.dto.ResultFieldDefCreateRequest;
import avicit.form.resultshare.dto.ResultFieldDefResponse;
import avicit.form.resultshare.dto.ResultFieldDefUpdateRequest;
import avicit.form.resultshare.dao.ResultFieldDefDao;
import avicit.form.resultshare.dao.ResultFieldValueDao;
import avicit.form.resultshare.entity.ResultCategory;
import avicit.form.resultshare.entity.ResultFieldDef;
import avicit.form.resultshare.entity.ResultFieldValue;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * {@link IResultFieldDefService} 实现。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
@Service
public class ResultFieldDefServiceImpl
        extends BaseServiceImpl<ResultFieldDefDao, ResultFieldDef>
        implements IResultFieldDefService {

    /** 字段键格式：field_0001 */
    private static final Pattern FIELD_KEY_PATTERN = Pattern.compile("^field_(\\d+)$");
    private static final String FIELD_KEY_PREFIX = "field_";

    private static final Comparator<ResultFieldDef> DEF_COMPARATOR = new Comparator<ResultFieldDef>() {
        @Override
        public int compare(ResultFieldDef a, ResultFieldDef b) {
            long sa = a.getSortNo() == null ? Long.MAX_VALUE : a.getSortNo();
            long sb = b.getSortNo() == null ? Long.MAX_VALUE : b.getSortNo();
            if (sa != sb) {
                return Long.compare(sa, sb);
            }
            long ia = a.getId() == null ? Long.MAX_VALUE : a.getId();
            long ib = b.getId() == null ? Long.MAX_VALUE : b.getId();
            return Long.compare(ia, ib);
        }
    };

    @Autowired
    private IResultCategoryService categoryService;

    @Autowired
    private ResultFieldValueDao resultFieldValueDao;

    @Override
    @Transactional(readOnly = true)
    public List<ResultFieldDefResponse> listByCategory(Long categoryId) {
        List<ResultFieldDef> defs = new ArrayList<ResultFieldDef>();
        for (ResultFieldDef d : baseMapper.selectList()) {
            if (categoryId == null || categoryId.equals(d.getCategoryId())) {
                defs.add(d);
            }
        }
        Collections.sort(defs, DEF_COMPARATOR);
        List<ResultFieldDefResponse> out = new ArrayList<ResultFieldDefResponse>(defs.size());
        for (ResultFieldDef d : defs) {
            out.add(ResultFieldDefResponse.from(d));
        }
        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public ResultFieldDefResponse detail(Long id) {
        return ResultFieldDefResponse.from(baseMapper.selectById(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ResultFieldDefCreateRequest request) {
        if (request == null) {
            throw new ResultShareException("请求不能为空");
        }
        if (request.getCategoryId() == null) {
            throw new ResultShareException("归属分类不能为空");
        }
        if (isBlank(request.getFieldName())) {
            throw new ResultShareException("字段名称不能为空");
        }
        if (!FieldTypeEnum.isValid(request.getFieldType())) {
            throw new ResultShareException("不支持的字段类型: " + request.getFieldType());
        }
        ResultCategory category = categoryService.getById(request.getCategoryId());
        if (category == null) {
            throw new ResultShareException("分类不存在: " + request.getCategoryId());
        }
        if (!"1".equals(category.getCanHoldData())) {
            throw new ResultShareException("该分类不可挂成果，不能定义字段");
        }
        FieldTypeEnum type = FieldTypeEnum.of(request.getFieldType());
        ResultFieldDef e = request.toEntity();
        // USER/ORG 本期降级为 TEXT（决策 A5）
        e.setFieldType(type.effectiveStorageCode());
        e.setFieldKey(nextFieldKey());
        if (isBlank(e.getStatus())) {
            e.setStatus("ENABLED");
        }
        e.setIsSystem("0");
        // 平台新建字段一律为非采集字段；被数据同步映射选中后才由同步配置置为 '1'
        e.setSourceType("0");
        e.setSyncConfigId(null);
        if (isBlank(e.getIsRequired())) {
            e.setIsRequired("0");
        }
        if (e.getOptionsSource() == null) {
            e.setOptionsSource(type.isOptionBased() ? "STATIC" : "NONE");
        }
        if (isBlank(e.getIsDefaultSort())) {
            e.setIsDefaultSort("0");
        }
        if (isBlank(e.getDefaultSortDir())) {
            e.setDefaultSortDir("ASC");
        }
        normalizeDefaultSort(e);
        baseMapper.insert(e);
        return e.getId();
    }

    /**
     * 生成下一个字段键（field_%04d）：扫描现有键取数值最大值 + 1。
     *
     * @return 新字段键
     */
    private String nextFieldKey() {
        long max = 0L;
        for (ResultFieldDef d : baseMapper.selectList()) {
            String key = d.getFieldKey();
            if (key == null) {
                continue;
            }
            Matcher m = FIELD_KEY_PATTERN.matcher(key.trim());
            if (m.matches()) {
                try {
                    long n = Long.parseLong(m.group(1));
                    if (n > max) {
                        max = n;
                    }
                } catch (NumberFormatException ignore) {
                    // 忽略超大数值，视为不参与自增
                }
            }
        }
        long next = max + 1;
        if (next <= 9999) {
            return String.format(FIELD_KEY_PREFIX + "%04d", next);
        }
        return FIELD_KEY_PREFIX + next;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean update(Long id, ResultFieldDefUpdateRequest request) {
        ResultFieldDef exist = baseMapper.selectById(id);
        if (exist == null) {
            throw new ResultShareException("字段不存在: " + id);
        }
        if (request == null) {
            throw new ResultShareException("请求不能为空");
        }
        // fieldKey 不可改：仅允许"未传"或"与现值一致"
        if (request.getFieldKey() != null
                && !request.getFieldKey().equals(exist.getFieldKey())) {
            throw new ResultShareException("字段键不可修改");
        }
        // 采集字段（SOURCE_TYPE='1'）：数据语义锁定，只放行展示类属性（列宽/排序/显隐/筛选/检索）
        if (isSyncLocked(exist)) {
            assertNoDataChange(exist, request);
        }
        if (request.getFieldType() != null) {
            if (!FieldTypeEnum.isValid(request.getFieldType())) {
                throw new ResultShareException("不支持的字段类型: " + request.getFieldType());
            }
            exist.setFieldType(FieldTypeEnum.of(request.getFieldType()).effectiveStorageCode());
        }
        if (request.getFieldName() != null) {
            exist.setFieldName(request.getFieldName());
        }
        if (request.getIsRequired() != null) {
            exist.setIsRequired(request.getIsRequired());
        }
        if (request.getValidateRule() != null) {
            exist.setValidateRule(request.getValidateRule());
        }
        if (request.getValidateMessage() != null) {
            exist.setValidateMessage(request.getValidateMessage());
        }
        if (request.getShowInList() != null) {
            exist.setShowInList(request.getShowInList());
        }
        if (request.getShowInForm() != null) {
            exist.setShowInForm(request.getShowInForm());
        }
        if (request.getShowInDetail() != null) {
            exist.setShowInDetail(request.getShowInDetail());
        }
        if (request.getIsFilterable() != null) {
            exist.setIsFilterable(request.getIsFilterable());
        }
        if (request.getIsSearchable() != null) {
            exist.setIsSearchable(request.getIsSearchable());
        }
        if (request.getListWidth() != null) {
            exist.setListWidth(request.getListWidth());
        }
        if (request.getSortNo() != null) {
            exist.setSortNo(request.getSortNo());
        }
        if (request.getPlaceholder() != null) {
            exist.setPlaceholder(request.getPlaceholder());
        }
        if (request.getDefaultValue() != null) {
            exist.setDefaultValue(request.getDefaultValue());
        }
        if (request.getOptionsSource() != null) {
            exist.setOptionsSource(request.getOptionsSource());
        }
        if (request.getDictCode() != null) {
            exist.setDictCode(request.getDictCode());
        }
        if (request.getStatus() != null) {
            exist.setStatus(request.getStatus());
        }
        if (request.getIsDefaultSort() != null) {
            exist.setIsDefaultSort(request.getIsDefaultSort());
        }
        if (request.getDefaultSortDir() != null) {
            exist.setDefaultSortDir(request.getDefaultSortDir());
        }
        normalizeDefaultSort(exist);
        return baseMapper.updateById(exist) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long id) {
        ResultFieldDef exist = baseMapper.selectById(id);
        if (exist == null) {
            throw new ResultShareException("字段不存在: " + id);
        }
        if ("1".equals(exist.getIsSystem())) {
            throw new ResultShareException("系统字段不可删除，请停用");
        }
        if (isSyncLocked(exist)) {
            throw new ResultShareException("该字段由数据同步维护，请先在「字段配置 - 数据同步」中解除映射");
        }
        if (hasValue(exist.getFieldKey())) {
            throw new ResultShareException("该字段已有数据，不可删除，请停用");
        }
        return baseMapper.deleteById(id) > 0;
    }

    private boolean hasValue(String fieldKey) {
        if (fieldKey == null) {
            return false;
        }
        for (ResultFieldValue v : resultFieldValueDao.selectList()) {
            if (fieldKey.equals(v.getFieldKey())) {
                return true;
            }
        }
        return false;
    }

    @Override
    @Transactional(readOnly = true)
    public Set<String> filterableKeys(Long categoryId) {
        Set<String> keys = new LinkedHashSet<String>();
        for (ResultFieldDef d : baseMapper.selectList()) {
            if (categoryId != null && !categoryId.equals(d.getCategoryId())) {
                continue;
            }
            if (!"ENABLED".equalsIgnoreCase(d.getStatus())) {
                continue;
            }
            if ("1".equals(d.getIsFilterable())) {
                keys.add(d.getFieldKey());
            }
        }
        return keys;
    }

    @Override
    @Transactional(readOnly = true)
    public Set<String> searchableKeys(Long categoryId) {
        Set<String> keys = new LinkedHashSet<String>();
        for (ResultFieldDef d : baseMapper.selectList()) {
            if (categoryId != null && !categoryId.equals(d.getCategoryId())) {
                continue;
            }
            if (!"ENABLED".equalsIgnoreCase(d.getStatus())) {
                continue;
            }
            if ("1".equals(d.getIsSearchable())) {
                keys.add(d.getFieldKey());
            }
        }
        return keys;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResultFieldDef> listEnabledByCategory(Long categoryId) {
        List<ResultFieldDef> defs = new ArrayList<ResultFieldDef>();
        for (ResultFieldDef d : baseMapper.selectList()) {
            if (categoryId != null && !categoryId.equals(d.getCategoryId())) {
                continue;
            }
            if ("ENABLED".equalsIgnoreCase(d.getStatus())) {
                defs.add(d);
            }
        }
        Collections.sort(defs, DEF_COMPARATOR);
        return defs;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, ResultFieldDef> keyMapByCategory(Long categoryId) {
        Map<String, ResultFieldDef> map = new HashMap<String, ResultFieldDef>();
        for (ResultFieldDef d : listEnabledByCategory(categoryId)) {
            map.put(d.getFieldKey(), d);
        }
        return map;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateStatus(Long id, String status) {
        ResultFieldDef exist = baseMapper.selectById(id);
        if (exist == null) {
            throw new ResultShareException("记录不存在");
        }
        if (status == null || (!"ENABLED".equals(status) && !"DISABLED".equals(status))) {
            throw new ResultShareException("不支持的字段状态: " + status);
        }
        exist.setStatus(status);
        return baseMapper.updateById(exist) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int sort(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        int affected = 0;
        long sortNo = 10L;
        for (Long id : ids) {
            if (id == null) {
                continue;
            }
            ResultFieldDef exist = baseMapper.selectById(id);
            if (exist == null) {
                continue;
            }
            exist.setSortNo(sortNo);
            affected += baseMapper.updateById(exist);
            sortNo += 10L;
        }
        return affected;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int inherit(Long categoryId, Long fromCategoryId) {
        if (categoryId == null || fromCategoryId == null) {
            throw new ResultShareException("目标分类与来源分类不能为空");
        }
        ResultCategory target = categoryService.getById(categoryId);
        if (target == null) {
            throw new ResultShareException("记录不存在");
        }
        if (!"1".equals(target.getCanHoldData())) {
            throw new ResultShareException("该分类不可挂成果，不能定义字段");
        }
        List<ResultFieldDef> source = listEnabledByCategory(fromCategoryId);
        int copied = 0;
        for (ResultFieldDef src : source) {
            ResultFieldDef copy = new ResultFieldDef();
            copy.setCategoryId(categoryId);
            copy.setFieldKey(nextFieldKey());
            copy.setFieldName(src.getFieldName());
            copy.setFieldType(src.getFieldType());
            copy.setIsRequired(src.getIsRequired());
            copy.setValidateRule(src.getValidateRule());
            copy.setValidateMessage(src.getValidateMessage());
            copy.setShowInList(src.getShowInList());
            copy.setShowInForm(src.getShowInForm());
            copy.setShowInDetail(src.getShowInDetail());
            copy.setIsFilterable(src.getIsFilterable());
            copy.setIsSearchable(src.getIsSearchable());
            copy.setIsDefaultSort(src.getIsDefaultSort());
            copy.setDefaultSortDir(src.getDefaultSortDir());
            copy.setListWidth(src.getListWidth());
            copy.setSortNo(src.getSortNo());
            copy.setPlaceholder(src.getPlaceholder());
            copy.setDefaultValue(src.getDefaultValue());
            copy.setOptionsSource(src.getOptionsSource());
            copy.setDictCode(src.getDictCode());
            copy.setStatus("ENABLED");
            copy.setIsSystem("0");
            copy.setSourceType("0");
            copy.setSyncConfigId(null);
            normalizeDefaultSort(copy);
            baseMapper.insert(copy);
            copied++;
        }
        return copied;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> changeType(Long id, String fieldType, boolean confirm) {
        ResultFieldDef exist = baseMapper.selectById(id);
        if (exist == null) {
            throw new ResultShareException("记录不存在");
        }
        if (!FieldTypeEnum.isValid(fieldType)) {
            throw new ResultShareException("不支持的字段类型: " + fieldType);
        }
        if (isSyncLocked(exist)) {
            throw new ResultShareException("该字段由数据同步维护，不可修改类型");
        }
        FieldTypeEnum target = FieldTypeEnum.of(fieldType);
        long affected = countValues(exist.getFieldKey());
        Map<String, Object> result = new java.util.LinkedHashMap<String, Object>();
        result.put("fieldKey", exist.getFieldKey());
        result.put("fieldName", exist.getFieldName());
        result.put("currentType", exist.getFieldType());
        result.put("targetType", target.effectiveStorageCode());
        result.put("targetTypeLabel", target.getLabel());
        result.put("affectedRows", affected);
        if (!confirm) {
            result.put("applied", false);
            return result;
        }
        exist.setFieldType(target.effectiveStorageCode());
        // 新类型不再支持默认排序时，一并清除配置，避免留下失效的排序项
        normalizeDefaultSort(exist);
        baseMapper.updateById(exist);
        result.put("applied", true);
        return result;
    }

    private long countValues(String fieldKey) {
        if (fieldKey == null) {
            return 0L;
        }
        long count = 0L;
        for (ResultFieldValue v : resultFieldValueDao.selectList()) {
            if (fieldKey.equals(v.getFieldKey())) {
                count++;
            }
        }
        return count;
    }

    /**
     * 是否为「数据同步维护」字段（定义锁 + 值只读）。
     */
    private static boolean isSyncLocked(ResultFieldDef def) {
        return def != null && "1".equals(def.getSourceType());
    }

    /**
     * 采集字段的"数据语义"属性锁定校验：仅当请求显式传值且与现值不同才拒绝。
     *
     * <p>放行项（纯展示，不影响采集数据）：{@code showInList / showInForm / showInDetail /
     * sortNo / listWidth / isFilterable / isSearchable / status}。</p>
     */
    private static void assertNoDataChange(ResultFieldDef exist, ResultFieldDefUpdateRequest request) {
        checkSame("字段名称", exist.getFieldName(), request.getFieldName());
        checkSame("字段类型", exist.getFieldType(), request.getFieldType());
        checkSame("必填设置", exist.getIsRequired(), request.getIsRequired());
        checkSame("校验规则", exist.getValidateRule(), request.getValidateRule());
        checkSame("校验提示", exist.getValidateMessage(), request.getValidateMessage());
        checkSame("选项来源", exist.getOptionsSource(), request.getOptionsSource());
        checkSame("字典编码", exist.getDictCode(), request.getDictCode());
        checkSame("默认值", exist.getDefaultValue(), request.getDefaultValue());
        checkSame("输入提示", exist.getPlaceholder(), request.getPlaceholder());
    }

    private static void checkSame(String label, String current, String submitted) {
        if (submitted == null) {
            return; // 未传 = 不修改
        }
        String cur = current == null ? "" : current.trim();
        if (!cur.equals(submitted.trim())) {
            throw new ResultShareException("该字段由数据同步维护，不可修改" + label);
        }
    }

    /**
     * 归一化「默认排序」配置：
     * <ul>
     *   <li>只有 DATE / DATETIME / SELECT 三种类型允许开启，其余类型强制 '0'；</li>
     *   <li>方向只认 DESC，其余一律 ASC。</li>
     * </ul>
     *
     * <p>放在 create / update / inherit / changeType 四处统一调用，避免字段类型
     * 变更后留下失效的排序配置。</p>
     */
    private static void normalizeDefaultSort(ResultFieldDef def) {
        if (def == null) {
            return;
        }
        String type = def.getFieldType();
        boolean sortable = "DATE".equalsIgnoreCase(type)
                || "DATETIME".equalsIgnoreCase(type)
                || "SELECT".equalsIgnoreCase(type);
        if (!sortable || !"1".equals(def.getIsDefaultSort())) {
            def.setIsDefaultSort("0");
            def.setDefaultSortDir("ASC");
        } else if (!"DESC".equalsIgnoreCase(def.getDefaultSortDir())) {
            def.setDefaultSortDir("ASC");
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
