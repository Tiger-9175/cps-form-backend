package avicit.form.datagovernance.mdm.service;

import avicit.form.datagovernance.mdm.util.MdmUserContext;
import avicit.form.datagovernance.entity.TableBusinessMeta;
import avicit.form.datagovernance.service.DataPreviewService;
import avicit.form.datagovernance.service.TableBusinessMetaService;
import avicit.form.datagovernance.mdm.dao.MdmDomainDao;
import avicit.form.datagovernance.mdm.entity.MdmAttributeDef;
import avicit.form.datagovernance.mdm.entity.MdmCodeRule;
import avicit.form.datagovernance.mdm.entity.MdmDomain;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * MDM 主数据域 Service 实现。
 * <p>
 * 提供主数据域、属性定义、编码规则的完整 CRUD 操作及编码生成、编码预览。
 * 关键操作（创建域、删除域、生成编码）均使用 {@link Transactional} 保证数据一致性。
 * </p>
 *
 * @author OracleTrac Team
 * @since V4.0.0
 */
@Service
@DS("lcqd")
public class MdmDomainServiceImpl implements MdmDomainService {

    private static final Logger log = LoggerFactory.getLogger(MdmDomainServiceImpl.class);

    // 2026-11-23：允许无参数写法。原正则只匹配 {SEQ:4} / {RANDOM:3}，
    // 用户在模板里写 {SEQ} 时既不替换也不报错，前端预览会原样显示占位符。
    private static final Pattern SEQ_PATTERN = Pattern.compile("\\{SEQ(?::(\\d+))?\\}");
    private static final Pattern DATE_PATTERN = Pattern.compile("\\{DATE:?\\d*\\}");
    private static final Pattern RANDOM_PATTERN = Pattern.compile("\\{RANDOM(?::(\\d+))?\\}");

    @Autowired
    private MdmDomainDao mdmDomainDao;

    @Autowired
    private TableBusinessMetaService tableBusinessMetaService;

    @Autowired
    private DataPreviewService dataPreviewService;

    @Override
    public List<MdmDomain> listDomains(String keyword) {
        log.debug("查询主数据域列表, keyword={}", keyword);
        List<MdmDomain> list = mdmDomainDao.findAllDomains(keyword);
        return list != null ? list : Collections.emptyList();
    }

    @Override
    public MdmDomain getDomainById(Long id) {
        log.debug("根据ID获取主数据域, id={}", id);
        return mdmDomainDao.findDomainById(id);
    }

    @Override
    public MdmDomain getDomainByCode(String domainCode) {
        log.debug("根据编码获取主数据域, domainCode={}", domainCode);
        return mdmDomainDao.findDomainByCode(domainCode);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MdmDomain createDomain(MdmDomain domain) {
        // 2026-12-01：写入审计字段（表里有列但此前从未赋值）
        String _op = MdmUserContext.currentUser();
        if (domain.getCreateBy() == null || domain.getCreateBy().trim().isEmpty()) {
            domain.setCreateBy(_op);
        }
        domain.setUpdateBy(_op);
        log.info("创建主数据域, domainCode={}", domain.getDomainCode());
        MdmDomain existing = mdmDomainDao.findDomainByCode(domain.getDomainCode());
        if (existing != null) {
            throw new IllegalArgumentException("主数据域编码已存在: " + domain.getDomainCode());
        }
        mdmDomainDao.insertDomain(domain);
        return domain;
    }

    @Override
    public MdmDomain updateDomain(MdmDomain domain) {
        // 2026-12-01：写入审计字段（表里有列但此前从未赋值）
        String _op = MdmUserContext.currentUser();
        domain.setUpdateBy(_op);
        log.info("更新主数据域, id={}", domain.getId());
        mdmDomainDao.updateDomain(domain);
        return domain;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDomain(Long id) {
        log.info("删除主数据域, id={}", id);
        long recordCount = mdmDomainDao.countRecordsByDomainId(id);
        if (recordCount > 0) {
            throw new IllegalStateException("主数据域下存在 " + recordCount + " 条记录，无法删除");
        }
        mdmDomainDao.deleteDomain(id);
    }

    @Override
    public List<MdmAttributeDef> getAttributesByDomainId(Long domainId) {
        log.debug("查询域下属性定义, domainId={}", domainId);
        List<MdmAttributeDef> list = mdmDomainDao.findAttributesByDomainId(domainId);
        return list != null ? list : Collections.emptyList();
    }

    @Override
    public MdmAttributeDef createAttribute(MdmAttributeDef attr) {
        // 2026-12-01：写入审计字段（表里有列但此前从未赋值）
        String _op = MdmUserContext.currentUser();
        if (attr.getCreateBy() == null || attr.getCreateBy().trim().isEmpty()) {
            attr.setCreateBy(_op);
        }
        attr.setUpdateBy(_op);
        log.info("创建属性定义, attrName={}, domainId={}", attr.getAttrName(), attr.getDomainId());
        if (attr.getSourceType() == null || attr.getSourceType().isEmpty()) {
            attr.setSourceType("MANUAL");
        }
        mdmDomainDao.insertAttribute(attr);
        return attr;
    }

    @Override
    public MdmAttributeDef updateAttribute(MdmAttributeDef attr) {
        // 2026-12-01：写入审计字段（表里有列但此前从未赋值）
        String _op = MdmUserContext.currentUser();
        attr.setUpdateBy(_op);
        log.info("更新属性定义, id={}", attr.getId());
        MdmAttributeDef existing = mdmDomainDao.findAttributeById(attr.getId());
        if (existing != null && "META_TABLE".equalsIgnoreCase(existing.getSourceType())) {
            throw new IllegalArgumentException("该属性由关联元数据表自动导入，不可编辑");
        }
        mdmDomainDao.updateAttribute(attr);
        return attr;
    }

    @Override
    public void deleteAttribute(Long id) {
        log.info("删除属性定义, id={}", id);
        mdmDomainDao.deleteAttribute(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int importAttributesFromMetaTable(Long domainId, Long metaTableId) {
        if (domainId == null) {
            throw new IllegalArgumentException("主数据域ID不能为空");
        }
        if (metaTableId == null) {
            return 0;
        }
        log.info("导入元数据表字段到属性定义, domainId={}, metaTableId={}", domainId, metaTableId);

        TableBusinessMeta meta = tableBusinessMetaService.getTableMetaDetailById(metaTableId);
        if (meta == null || meta.getTableName() == null || meta.getTableName().trim().isEmpty()) {
            throw new IllegalArgumentException("关联元数据表不存在: id=" + metaTableId);
        }
        String tableName = meta.getTableName().trim();

        List<Map<String, Object>> columns;
        try {
            columns = dataPreviewService.getTableSchema(tableName);
        } catch (Exception e) {
            log.error("读取元数据表字段失败, tableName={}", tableName, e);
            throw new IllegalArgumentException("读取元数据表字段失败，" + tableName + "：" + e.getMessage(), e);
        }
        if (columns == null || columns.isEmpty()) {
            log.warn("元数据表无可用字段, tableName={}", tableName);
            return 0;
        }

        // 已存在的属性编码集合，用于去重，避免编辑场景重复导入
        Set<String> existingCodes = new HashSet<>();
        List<MdmAttributeDef> existing = mdmDomainDao.findAttributesByDomainId(domainId);
        if (existing != null) {
            for (MdmAttributeDef def : existing) {
                if (def.getAttrCode() != null) {
                    existingCodes.add(def.getAttrCode().trim().toUpperCase());
                }
            }
        }

        int created = 0;
        int sortIndex = existing != null ? existing.size() + 1 : 1;
        for (Map<String, Object> col : columns) {
            String columnName = str(col.get("columnName"));
            if (columnName == null || columnName.trim().isEmpty()) {
                continue;
            }
            String code = columnName.trim();
            if (existingCodes.contains(code.toUpperCase())) {
                continue;
            }

            MdmAttributeDef attr = new MdmAttributeDef();
            attr.setDomainId(domainId);
            attr.setAttrCode(code);
            String comment = str(col.get("comments"));
            String businessName = str(col.get("businessName"));
            attr.setAttrName((businessName != null && !businessName.isEmpty()) ? businessName
                    : (comment != null && !comment.isEmpty()) ? comment : code);
            attr.setAttrType("COLUMN");
            attr.setSourceType("META_TABLE");
            attr.setDataType(normalizeDataType(str(col.get("dataType"))));
            Integer length = toInt(col.get("dataLength"), 0);
            attr.setLength(length != null && length > 0 ? length : null);
            String nullable = str(col.get("nullable"));
            attr.setIsRequired("N".equalsIgnoreCase(nullable) ? "Y" : "N");
            attr.setIsPrimary("N");
            attr.setSortOrder(sortIndex++);
            attr.setDescription(comment);
            mdmDomainDao.insertAttribute(attr);
            existingCodes.add(code.toUpperCase());
            created++;
        }
        log.info("元数据表字段导入完成, tableName={}, 新增={}", tableName, created);
        return created;
    }

    @Override
    public void updateAttributeSort(Long id, Integer sortOrder) {
        log.debug("更新属性排序, id={}, sortOrder={}", id, sortOrder);
        mdmDomainDao.updateAttributeSort(id, sortOrder);
    }

    @Override
    public MdmCodeRule getCodeRuleByDomainId(Long domainId) {
        log.debug("查询编码规则, domainId={}", domainId);
        MdmCodeRule rule = mdmDomainDao.findCodeRuleByDomainId(domainId);
        if (rule != null && (rule.getRulePattern() == null || rule.getRulePattern().isEmpty())) {
            // 编码模式未被持久化时，依据前缀与序列长度兜底重建，保证预览可用
            StringBuilder pattern = new StringBuilder();
            if (rule.getPrefix() != null && !rule.getPrefix().isEmpty()) {
                pattern.append("{PREFIX}");
            }
            int seqLen = rule.getSeqLength() == null ? 6 : rule.getSeqLength();
            pattern.append("{SEQ:").append(seqLen).append("}");
            rule.setRulePattern(pattern.toString());
        }
        return rule;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MdmCodeRule saveCodeRule(MdmCodeRule rule) {
        // 2026-12-01：写入审计字段（表里有列但此前从未赋值）
        String _op = MdmUserContext.currentUser();
        if (rule.getCreateBy() == null || rule.getCreateBy().trim().isEmpty()) {
            rule.setCreateBy(_op);
        }
        rule.setUpdateBy(_op);
        log.info("保存编码规则, domainId={}", rule.getDomainId());
        if (rule.getRuleType() == null || rule.getRuleType().isEmpty()) {
            rule.setRuleType("AUTO");
        }
        MdmCodeRule existing = mdmDomainDao.findCodeRuleByDomainId(rule.getDomainId());
        if (existing != null) {
            rule.setId(existing.getId());
            mdmDomainDao.updateCodeRule(rule);
        } else {
            mdmDomainDao.insertCodeRule(rule);
        }
        return rule;
    }

    @Override
    public MdmCodeRule updateCodeRule(MdmCodeRule rule) {
        // 2026-12-01：写入审计字段（表里有列但此前从未赋值）
        String _op = MdmUserContext.currentUser();
        rule.setUpdateBy(_op);
        log.info("更新编码规则, id={}", rule.getId());
        if (rule.getRuleType() == null || rule.getRuleType().isEmpty()) {
            rule.setRuleType("AUTO");
        }
        mdmDomainDao.updateCodeRule(rule);
        return rule;
    }

    @Override
    public String previewCode(Map<String, Object> params) {
        if (params == null) {
            return "-";
        }
        String rulePattern = str(params.get("rulePattern"));
        if (rulePattern == null || rulePattern.isEmpty()) {
            return "-";
        }
        String prefix = str(params.get("prefix"));
        String domainCode = str(params.get("domainCode"));
        int seqLen = toInt(params.get("seqLength"), 6);
        long currentSeq = toLong(params.get("currentSeq"), 1L);
        boolean includeDomain = toBool(params.get("includeDomain"));
        boolean includeDate = toBool(params.get("includeDate"));
        String dateFormat = str(params.get("dateFormat"));
        int randomLength = toInt(params.get("randomLength"), 0);

        String result = rulePattern;
        result = result.replace("{PREFIX}", prefix == null ? "" : prefix);
        result = result.replace("{DOMAIN}", includeDomain && domainCode != null ? domainCode : "");
        result = replaceSeq(result, seqLen, currentSeq);
        result = replaceDate(result, includeDate, dateFormat);
        result = replaceRandom(result, randomLength);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public long generateNextCode(Long domainId) {
        log.debug("生成下一个编码值, domainId={}", domainId);
        MdmCodeRule rule = mdmDomainDao.findCodeRuleByDomainId(domainId);
        if (rule == null) {
            throw new IllegalStateException("主数据域 " + domainId + " 未配置编码规则");
        }
        long currentSeq = mdmDomainDao.incrementSeqForUpdate(rule.getId());
        long nextSeq = currentSeq + 1;
        rule.setCurrentSeq(nextSeq);
        mdmDomainDao.updateCodeRule(rule);
        log.info("生成编码值: domainId={}, seq={}", domainId, nextSeq);
        return nextSeq;
    }

    /**
     * 生成完整编码（2026-11-23 新增）。
     *
     * <p>原 {@link #generateNextCode(Long)} 只返回流水号（1、2、3），配置的
     * PREFIX / DATE_FORMAT / SEPARATOR 全部未生效，主数据编码退化成纯数字。
     * 本方法在自增流水号后复用 {@link #previewCode(Map)} 的占位符替换，
     * 保证「预览」与「实际生成」口径一致。</p>
     *
     * <p>规则未配置 rulePattern 时，退化为「前缀 + 补零序号」，
     * 避免返回 previewCode 对空模板输出的占位符。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public String generateCode(Long domainId) {
        log.debug("生成完整编码, domainId={}", domainId);
        MdmCodeRule rule = mdmDomainDao.findCodeRuleByDomainId(domainId);
        if (rule == null) {
            throw new IllegalStateException("主数据域 " + domainId + " 未配置编码规则");
        }

        // incrementSeqForUpdate 返回自增前的值，+1 才是本次可用的序号
        long nextSeq = mdmDomainDao.incrementSeqForUpdate(rule.getId()) + 1;
        rule.setCurrentSeq(nextSeq);
        mdmDomainDao.updateCodeRule(rule);

        String pattern = rule.getRulePattern();
        if (pattern == null || pattern.trim().isEmpty()) {
            String prefix = rule.getPrefix() == null ? "" : rule.getPrefix();
            int len = rule.getSeqLength() == null ? 6 : rule.getSeqLength();
            String code = prefix + pad(nextSeq, len);
            log.info("生成编码(无模板): domainId={}, code={}", domainId, code);
            return code;
        }

        MdmDomain domain = mdmDomainDao.findDomainById(domainId);
        Map<String, Object> params = new HashMap<>();
        params.put("rulePattern", pattern);
        params.put("prefix", rule.getPrefix());
        params.put("domainCode", domain != null ? domain.getDomainCode() : null);
        params.put("seqLength", rule.getSeqLength());
        params.put("currentSeq", nextSeq);
        params.put("includeDomain", rule.getIncludeDomain());
        params.put("includeDate", rule.getIncludeDate());
        params.put("dateFormat", rule.getDateFormat());
        params.put("randomLength", rule.getRandomLength());

        String code = previewCode(params);
        log.info("生成编码: domainId={}, seq={}, code={}", domainId, nextSeq, code);
        return code;
    }

    // ==================== 编码预览辅助方法 ====================

    private String replaceSeq(String input, int seqLen, long currentSeq) {
        Matcher m = SEQ_PATTERN.matcher(input);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            int len = seqLen;
            try {
                len = Integer.parseInt(m.group(1));
            } catch (NumberFormatException ignore) {
                // 使用默认长度
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(pad(currentSeq, len)));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private String replaceDate(String input, boolean includeDate, String dateFormat) {
        if (!includeDate) {
            return DATE_PATTERN.matcher(input).replaceAll("");
        }
        String fmt = normalizeDateFormat(dateFormat);
        String dateStr = new SimpleDateFormat(fmt).format(new Date());
        Matcher m = DATE_PATTERN.matcher(input);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            m.appendReplacement(sb, Matcher.quoteReplacement(dateStr));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private String replaceRandom(String input, int randomLength) {
        Matcher m = RANDOM_PATTERN.matcher(input);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            int len = randomLength;
            try {
                len = Integer.parseInt(m.group(1));
            } catch (NumberFormatException ignore) {
                // 使用默认长度
            }
            if (len <= 0) {
                len = 4;
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(randomDigits(len)));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private String normalizeDateFormat(String dateFormat) {
        if (dateFormat == null || dateFormat.isEmpty()) {
            return "yyyyMMdd";
        }
        if (dateFormat.equalsIgnoreCase("YYYYMMDD")) {
            return "yyyyMMdd";
        }
        if (dateFormat.equalsIgnoreCase("yyMMdd")) {
            return "yyMMdd";
        }
        if (dateFormat.equalsIgnoreCase("YYYY")) {
            return "yyyy";
        }
        if (dateFormat.equalsIgnoreCase("YY")) {
            return "yy";
        }
        return dateFormat;
    }

    private String pad(long value, int len) {
        String s = String.valueOf(value);
        if (s.length() >= len) {
            return s;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = s.length(); i < len; i++) {
            sb.append('0');
        }
        return sb.append(s).toString();
    }

    private String randomDigits(int len) {
        java.util.Random random = new java.util.Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    private String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private int toInt(Object value, int def) {
        if (value == null) {
            return def;
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private long toLong(Object value, long def) {
        if (value == null) {
            return def;
        }
        try {
            return Long.parseLong(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private boolean toBool(Object value) {
        if (value == null) {
            return false;
        }
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        String s = String.valueOf(value).trim();
        return "1".equals(s) || "true".equalsIgnoreCase(s) || "Y".equalsIgnoreCase(s);
    }

    /**
     * 归一化 Oracle 列类型：去除括号及精度信息，统一为大写基础类型。
     * 例如 "VARCHAR2(20)" -> "VARCHAR2"，"NUMBER(10,2)" -> "NUMBER"。
     */
    private String normalizeDataType(String dataType) {
        if (dataType == null || dataType.trim().isEmpty()) {
            return "VARCHAR2";
        }
        String t = dataType.trim().toUpperCase();
        int paren = t.indexOf('(');
        if (paren > 0) {
            t = t.substring(0, paren).trim();
        }
        return t;
    }
}
