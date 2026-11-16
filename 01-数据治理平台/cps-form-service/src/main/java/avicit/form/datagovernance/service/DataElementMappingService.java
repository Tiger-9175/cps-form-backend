package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dao.BusinessMetaDao;
import avicit.form.datagovernance.dao.DataElementDao;
import avicit.form.datagovernance.dao.DataElementMappingDao;
import avicit.form.datagovernance.entity.DataElement;
import avicit.form.datagovernance.entity.DataElementMapping;
import avicit.form.datagovernance.entity.OracleColumnInfo;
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
 * 数据元字段映射与合规检查服务
 *
 * <p>对应数据标准菜单「数据元管理 - 字段映射」与「数据元管理 - 合规检查」。
 * 字段映射将数据元（语义字段定义）映射到物理表/字段（来自 Oracle ALL_TABLES /
 * ALL_TAB_COLUMNS 真实元数据）；合规检查基于映射记录比对字段类型/长度与数据元
 * 标准，回写合规状态与差异说明。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-19
 */
@Service
@DS("lcqd")
public class DataElementMappingService {

    private static final Logger log = LoggerFactory.getLogger(DataElementMappingService.class);

    @Autowired
    private DataElementMappingDao mappingDao;

    @Autowired
    private DataElementDao dataElementDao;

    @Autowired
    private BusinessMetaDao businessMetaDao;

    /** 分页查询字段映射列表 */
    public PageResult<DataElementMapping> getList(Map<String, Object> pageQuery) {
        String elementCode = (String) pageQuery.get("elementCode");
        String complianceStatus = (String) pageQuery.get("complianceStatus");
        String keyword = (String) pageQuery.get("keyword");
        int pageNum = pageQuery.get("pageNum") != null ? Integer.parseInt(pageQuery.get("pageNum").toString()) : 1;
        int pageSize = pageQuery.get("pageSize") != null ? Integer.parseInt(pageQuery.get("pageSize").toString()) : 20;
        int offset = (pageNum - 1) * pageSize;

        Map<String, Object> params = new HashMap<>();
        if (elementCode != null && !elementCode.trim().isEmpty()) {
            params.put("elementCode", elementCode.trim());
        }
        if (complianceStatus != null && !complianceStatus.trim().isEmpty()) {
            params.put("complianceStatus", complianceStatus.trim());
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            params.put("keyword", keyword.trim());
        }
        params.put("offset", offset);
        params.put("limit", pageSize);

        List<DataElementMapping> list = mappingDao.findPage(params);
        int total = mappingDao.countPage(params);
        for (DataElementMapping m : list) {
            m.setAnchorKey(buildAnchorKey(m));
        }
        return new PageResult<>(list, total, pageNum, pageSize);
    }

    /** 查询物理字段列表（来自 Oracle 真实元数据），供映射下拉选择 */
    public List<Map<String, Object>> getColumns() {
        return loadPhysicalColumns();
    }

    /** 批量映射：为指定数据元生成其覆盖范围内的物理字段映射（并即时计算合规） */
    public int batchMap(String elementCode, String elementName) {
        List<Map<String, Object>> columns = loadPhysicalColumns();
        if (columns.isEmpty()) {
            log.warn("批量映射未找到物理字段，elementCode={}", elementCode);
            return 0;
        }

        DataElement element = findElementByCode(elementCode);
        Map<String, DataElementMapping> existing = new HashMap<>();
        for (DataElementMapping m : mappingDao.findAll()) {
            existing.put(keyOf(m), m);
        }

        int created = 0;
        for (Map<String, Object> col : columns) {
            String tableName = str(col.get("tableName"));
            String columnName = str(col.get("columnName"));
            if (tableName.isEmpty() || columnName.isEmpty()) {
                continue;
            }
            String key = elementCode + "|" + tableName + "|" + columnName;
            if (existing.containsKey(key)) {
                continue;
            }

            DataElementMapping m = new DataElementMapping();
            m.setElementCode(elementCode);
            m.setElementName(elementName);
            m.setTableName(tableName);
            m.setTablespaceName(str(col.get("tablespace")));
            m.setColumnName(columnName);
            m.setFieldType(str(col.get("dataType")));
            Object len = col.get("dataLength");
            m.setFieldLength(len != null ? Integer.parseInt(len.toString()) : null);
            m.setStatus("启用");
            applyCompliance(m, element);
            mappingDao.insert(toMap(m));
            existing.put(key, m);
            created++;
        }
        return created;
    }

    /** 执行合规检查：遍历全部映射，比对字段与数据元标准，回写结果并返回统计与明细 */
    public Map<String, Object> runCheck() {
        List<DataElementMapping> mappings = mappingDao.findAll();
        Map<String, DataElement> elementMap = loadElementMap();
        for (DataElementMapping m : mappings) {
            applyCompliance(m, elementMap.get(m.getElementCode()));
            mappingDao.update(toMap(m));
        }
        return buildOverview(mappings);
    }

    /** 查询合规检查概览（统计 + 明细 + 引用关系图谱，不回写） */
    public Map<String, Object> getOverview() {
        return buildOverview(mappingDao.findAll());
    }

    // ==================== 内部工具 ====================

    private List<Map<String, Object>> loadPhysicalColumns() {
        List<Map<String, Object>> result = new ArrayList<>();
        List<Map<String, Object>> tables = businessMetaDao.getAllTables();
        if (tables == null) {
            return result;
        }
        for (Map<String, Object> table : tables) {
            String tableName = str(table.getOrDefault("TABLE_NAME", table.get("tableName")));
            String tablespace = str(table.getOrDefault("TABLESPACE_NAME", table.get("tablespace")));
            if (tableName.isEmpty()) {
                continue;
            }
            List<OracleColumnInfo> columns = businessMetaDao.getTableColumns(tableName, tablespace);
            if (columns == null) {
                continue;
            }
            for (OracleColumnInfo c : columns) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("tableName", tableName);
                m.put("tablespace", tablespace);
                m.put("columnName", c.getColumnName());
                m.put("dataType", c.getDataType());
                m.put("dataLength", c.getDataLength());
                result.add(m);
            }
        }
        return result;
    }

    private Map<String, Object> buildOverview(List<DataElementMapping> mappings) {
        List<Map<String, Object>> results = new ArrayList<>();
        int passCount = 0;
        int failCount = 0;
        for (DataElementMapping m : mappings) {
            boolean pass = "一致".equals(m.getComplianceStatus());
            if (pass) {
                passCount++;
            } else {
                failCount++;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("fieldName", m.getColumnName());
            row.put("tableName", m.getTableName());
            row.put("elementName", m.getElementName());
            row.put("checkItem", "类型与长度一致性");
            row.put("result", pass ? "pass" : "fail");
            row.put("detail", m.getComplianceDetail());
            results.add(row);
        }

        int total = mappings.size();
        double rate = total == 0 ? 0 : Math.round(passCount * 1000.0 / total) / 10.0;

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalFields", total);
        stats.put("passCount", passCount);
        stats.put("failCount", failCount);
        stats.put("complianceRate", rate);

        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("stats", stats);
        overview.put("results", results);
        overview.put("refTree", buildRefTree(mappings));
        return overview;
    }

    private List<Map<String, Object>> buildRefTree(List<DataElementMapping> mappings) {
        Map<String, Map<String, Object>> elementNodes = new LinkedHashMap<>();
        for (DataElementMapping m : mappings) {
            String elementKey = m.getElementCode();
            Map<String, Object> elementNode = elementNodes.get(elementKey);
            if (elementNode == null) {
                elementNode = new LinkedHashMap<>();
                elementNode.put("title", m.getElementName() != null ? m.getElementName() : m.getElementCode());
                elementNode.put("key", elementKey);
                elementNode.put("children", new ArrayList<Map<String, Object>>());
                elementNodes.put(elementKey, elementNode);
            }
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> tableChildren = (List<Map<String, Object>>) elementNode.get("children");

            Map<String, Object> tableNode = null;
            for (Map<String, Object> child : tableChildren) {
                if (m.getTableName() != null && m.getTableName().equals(child.get("key"))) {
                    tableNode = child;
                    break;
                }
            }
            if (tableNode == null) {
                tableNode = new LinkedHashMap<>();
                tableNode.put("title", m.getTableName());
                tableNode.put("key", m.getTableName());
                tableNode.put("children", new ArrayList<Map<String, Object>>());
                tableChildren.add(tableNode);
            }
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> columnChildren = (List<Map<String, Object>>) tableNode.get("children");
            Map<String, Object> columnNode = new LinkedHashMap<>();
            columnNode.put("title", m.getColumnName());
            columnNode.put("key", m.getTableName() + "." + m.getColumnName());
            columnChildren.add(columnNode);
        }
        return new ArrayList<Map<String, Object>>(elementNodes.values());
    }

    private void applyCompliance(DataElementMapping m, DataElement element) {
        String fieldType = normalize(m.getFieldType());
        if (fieldType == null || fieldType.isEmpty()) {
            m.setComplianceStatus("不一致");
            m.setComplianceDetail("字段缺少类型定义");
            return;
        }

        if (element == null) {
            m.setComplianceStatus("一致");
            m.setComplianceDetail(null);
            return;
        }

        String stdType = normalize(resolveStdType(element));
        if (stdType != null && !stdType.isEmpty()) {
            String fieldFamily = typeFamily(fieldType);
            String stdFamily = typeFamily(stdType);
            if (!fieldFamily.equals(stdFamily)) {
                m.setComplianceStatus("不一致");
                m.setComplianceDetail("字段类型不一致：字段 " + fieldType + "，标准 " + stdType);
                return;
            }
        }

        Integer requiredLen = parseLength(element.getDataFormat());
        if (requiredLen != null && m.getFieldLength() != null && m.getFieldLength() < requiredLen) {
            m.setComplianceStatus("不一致");
            m.setComplianceDetail("字段长度不足：需 ≥ " + requiredLen + "，实际 " + m.getFieldLength());
            return;
        }

        m.setComplianceStatus("一致");
        m.setComplianceDetail(null);
    }

    /** 从数据元解析用于比对的类型：优先 dataFormat 中的 SQL 类型，其次 dataType */
    private String resolveStdType(DataElement element) {
        String token = extractTypeToken(element.getDataFormat());
        if (token != null) {
            return token;
        }
        return element.getDataType();
    }

    private String extractTypeToken(String dataFormat) {
        if (dataFormat == null) {
            return null;
        }
        String s = dataFormat.trim();
        if (s.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (Character.isLetter(ch) || ch == '_') {
                sb.append(ch);
            } else {
                break;
            }
        }
        if (sb.length() == 0) {
            return null;
        }
        String token = sb.toString().toUpperCase();
        return isSqlType(token) ? token : null;
    }

    private boolean isSqlType(String t) {
        return t.equals("VARCHAR") || t.equals("VARCHAR2") || t.equals("CHAR") || t.equals("CLOB")
                || t.equals("NCHAR") || t.equals("NVARCHAR2") || t.equals("LONG")
                || t.equals("NUMBER") || t.equals("DECIMAL") || t.equals("NUMERIC") || t.equals("INTEGER")
                || t.equals("INT") || t.equals("FLOAT") || t.equals("DOUBLE")
                || t.equals("BINARY_FLOAT") || t.equals("BINARY_DOUBLE")
                || t.equals("DATE") || t.equals("TIMESTAMP") || t.equals("DATETIME");
    }

    private String typeFamily(String type) {
        String t = normalize(type);
        if (t == null) {
            return "";
        }
        if (t.equals("VARCHAR") || t.equals("VARCHAR2") || t.equals("CHAR") || t.equals("CLOB")
                || t.equals("NCHAR") || t.equals("NVARCHAR2") || t.equals("LONG")
                || t.equals("字符串") || t.equals("字符") || t.equals("文本") || t.equals("STRING")) {
            return "STRING";
        }
        if (t.equals("NUMBER") || t.equals("DECIMAL") || t.equals("NUMERIC") || t.equals("INTEGER")
                || t.equals("INT") || t.equals("FLOAT") || t.equals("DOUBLE")
                || t.equals("BINARY_FLOAT") || t.equals("BINARY_DOUBLE")
                || t.equals("数值") || t.equals("数字") || t.equals("整数") || t.equals("浮点") || t.equals("金额")) {
            return "NUMERIC";
        }
        if (t.equals("DATE") || t.equals("TIMESTAMP") || t.equals("DATETIME")
                || t.equals("日期") || t.equals("时间") || t.equals("日期时间")) {
            return "DATE";
        }
        return t;
    }

    private String normalize(String s) {
        if (s == null) {
            return null;
        }
        return s.trim().toUpperCase();
    }

    private Integer parseLength(String dataFormat) {
        if (dataFormat == null) {
            return null;
        }
        String s = dataFormat.trim();
        try {
            int comma = s.indexOf(',');
            if (comma > 0) {
                s = s.substring(0, comma);
            }
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private DataElement findElementByCode(String elementCode) {
        for (DataElement e : dataElementDao.findAll()) {
            if (e.getElementCode() != null && e.getElementCode().equals(elementCode)) {
                return e;
            }
        }
        return null;
    }

    private Map<String, DataElement> loadElementMap() {
        Map<String, DataElement> map = new HashMap<>();
        for (DataElement e : dataElementDao.findAll()) {
            if (e.getElementCode() != null) {
                map.put(e.getElementCode(), e);
            }
        }
        return map;
    }

    private Map<String, Object> toMap(DataElementMapping m) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", m.getId());
        map.put("elementCode", m.getElementCode());
        map.put("elementName", m.getElementName());
        map.put("tableName", m.getTableName());
        map.put("tablespaceName", m.getTablespaceName());
        map.put("columnName", m.getColumnName());
        map.put("fieldType", m.getFieldType());
        map.put("fieldLength", m.getFieldLength());
        map.put("complianceStatus", m.getComplianceStatus());
        map.put("complianceDetail", m.getComplianceDetail());
        map.put("status", m.getStatus());
        return map;
    }

    private String buildAnchorKey(DataElementMapping m) {
        StringBuilder sb = new StringBuilder();
        if (m.getTablespaceName() != null && !m.getTablespaceName().isEmpty()) {
            sb.append(m.getTablespaceName()).append("::");
        }
        sb.append(m.getTableName() == null ? "" : m.getTableName());
        sb.append(".");
        sb.append(m.getColumnName() == null ? "" : m.getColumnName());
        return sb.toString();
    }

    private String keyOf(DataElementMapping m) {
        return m.getElementCode() + "|" + m.getTableName() + "|" + m.getColumnName();
    }

    private String str(Object o) {
        return o == null ? "" : o.toString();
    }
}
