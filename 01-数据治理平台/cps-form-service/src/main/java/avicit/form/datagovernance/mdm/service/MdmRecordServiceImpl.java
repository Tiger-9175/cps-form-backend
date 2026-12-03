package avicit.form.datagovernance.mdm.service;

import avicit.form.datagovernance.mdm.util.MdmUserContext;
import avicit.form.datagovernance.mdm.dao.MdmMatchRuleDao;
import avicit.form.datagovernance.mdm.dao.MdmRecordDao;
import avicit.form.datagovernance.mdm.entity.MdmAttributeDef;
import avicit.form.datagovernance.mdm.entity.MdmMatchRule;
import avicit.form.datagovernance.mdm.entity.MdmRecord;
import avicit.form.datagovernance.mdm.entity.MdmRecordVersion;
import avicit.form.datagovernance.mdm.entity.MdmMergeLog;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * MDM 主数据记录 Service 实现。
 * <p>
 * 实现主数据记录的完整 CRUD，以及状态变更、批量导入导出、
 * 黄金记录标记、重复检测、合并、版本历史和分发管理。
 * </p>
 *
 * @author OracleTrac Team
 * @since V4.0.0
 */
@Service
@DS("lcqd")
public class MdmRecordServiceImpl implements MdmRecordService {

    private static final Logger log = LoggerFactory.getLogger(MdmRecordServiceImpl.class);

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Autowired
    private MdmRecordDao mdmRecordDao;

    /** 匹配规则：查重时按规则打分（2026-11-23 接入） */
    @Autowired
    private MdmMatchRuleDao mdmMatchRuleDao;

    /** 导出时读字段定义（决定导出哪些业务列） */
    @Autowired
    private avicit.form.datagovernance.mdm.dao.MdmDomainDao mdmDomainDao;

    /** 导出时按标签过滤 */
    @Autowired
    private avicit.form.datagovernance.mdm.dao.MdmTagDao mdmTagDao;

    /** 解析 attributesJson / weightConfig 用 */
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public List<MdmRecord> listRecords(Long domainId, String keyword, String status,
                                        Integer mappingVersion) {
        log.debug("查询记录列表, domainId={}, keyword={}, status={}, mappingVersion={}",
                  domainId, keyword, status, mappingVersion);
        List<MdmRecord> list = mdmRecordDao.findRecords(domainId, keyword, status, mappingVersion);
        if (list != null && !list.isEmpty()) {
            return list;
        }
        // 2026-12-03：主表没有命中且指定了版次 → 回查快照。
        // 主表只保留当前版次的数据，被更高版次重新采集后，旧版内容在版本快照里。
        if (mappingVersion != null) {
            List<MdmRecord> fromSnap = mdmRecordDao.findRecordsFromSnapshot(domainId, mappingVersion);
            if (fromSnap != null && !fromSnap.isEmpty()) {
                log.debug("版次 {} 的数据来自快照, 条数={}", mappingVersion, fromSnap.size());
                return fromSnap;
            }
        }
        return Collections.emptyList();
    }

    @Override
    public MdmRecord getRecordById(Long id) {
        log.debug("根据ID获取记录, id={}", id);
        return mdmRecordDao.findRecordById(id);
    }

    @Override
    public MdmRecord getRecordByCode(String recordCode) {
        log.debug("根据编码获取记录, recordCode={}", recordCode);
        return mdmRecordDao.findRecordByCode(recordCode);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MdmRecord createRecord(MdmRecord record) {
        log.info("创建记录, recordCode={}", record.getRecordCode());
        MdmRecord existing = mdmRecordDao.findRecordByCode(record.getRecordCode());
        if (existing != null) {
            throw new IllegalArgumentException("记录编码已存在: " + record.getRecordCode());
        }
        // 2026-12-01：写入创建人/更新人。此前表里一直有 CREATE_BY/UPDATE_BY 列，
        // 但实体与 Mapper 都没映射，导致所有记录的创建人恒为 NULL（审计断链）。
        String operator = MdmUserContext.currentUser();
        if (record.getCreateBy() == null || record.getCreateBy().trim().isEmpty()) {
            record.setCreateBy(operator);
        }
        if (record.getUpdateBy() == null || record.getUpdateBy().trim().isEmpty()) {
            record.setUpdateBy(operator);
        }
        mdmRecordDao.insertRecord(record);
        snapshotVersion(record, "CREATE", MdmUserContext.currentUser(), "创建记录");
        return record;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MdmRecord updateRecord(MdmRecord record) {
        log.info("更新记录, id={}", record.getId());
        MdmRecord old = mdmRecordDao.findRecordById(record.getId());
        if (old != null) {
            snapshotVersion(old, "UPDATE", MdmUserContext.currentUser(), "更新记录");
        }
        // 2026-12-01：更新人取当前登录用户（Mapper 里 updateBy 为空则不覆盖原值）
        record.setUpdateBy(MdmUserContext.currentUser());
        mdmRecordDao.updateRecord(record);
        return record;
    }

    @Override
    public void deleteRecord(Long id) {
        log.info("删除记录, id={}", id);
        mdmRecordDao.deleteRecord(id);
    }

    @Override
    public void changeStatus(Long id, String status) {
        log.info("变更记录状态, id={}, status={}", id, status);
        MdmRecord record = mdmRecordDao.findRecordById(id);
        if (record == null) {
            throw new IllegalArgumentException("记录不存在: " + id);
        }
        record.setStatus(status);
        mdmRecordDao.updateRecord(record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> batchImport(Long domainId, List<Map<String, Object>> rows, String operator) {
        log.info("批量导入记录, domainId={}, rows={}", domainId, rows == null ? 0 : rows.size());
        Map<String, Object> result = new HashMap<>();
        int total = rows == null ? 0 : rows.size();
        int success = 0;
        int skipped = 0;
        int failed = 0;
        List<Map<String, Object>> failedList = new ArrayList<>();
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                String code = str(row.get("recordCode"));
                if (code == null || code.trim().isEmpty()) {
                    failed++;
                    failedList.add(failEntry(row, "缺少 recordCode"));
                    continue;
                }
                if (mdmRecordDao.findRecordByCode(code) != null) {
                    skipped++;
                    continue;
                }
                MdmRecord record = new MdmRecord();
                record.setDomainId(domainId);
                record.setRecordCode(code);
                record.setRecordName(str(row.get("recordName"), code));
                record.setStatus(str(row.get("status"), "ACTIVE"));
                record.setIsGolden(str(row.get("isGolden"), "N"));
                record.setSource(str(row.get("source"), ""));
                // 2026-12-01：写入导入操作人。
                // 此前 operator 参数从 Controller 一路传进来，但方法内从未使用 ——
                // 导致批量导入的记录完全不知道是谁导的（CREATE_BY 恒为 NULL）。
                record.setCreateBy(operator);
                record.setUpdateBy(operator);
                // 标记数据来源为批量导入，便于驾驶舱区分 手工/采集/导入
                record.setDataSource("IMPORT");
                try {
                    mdmRecordDao.insertRecord(record);
                    success++;
                } catch (Exception e) {
                    failed++;
                    failedList.add(failEntry(row, e.getMessage()));
                }
            }
        }
        result.put("totalRows", total);
        result.put("successCount", success);
        result.put("skippedCount", skipped);
        result.put("failedCount", failed);
        result.put("failedList", failedList);
        return result;
    }

    @Override
    public Map<String, Object> exportRecords(Long domainId, String keyword, String status, String format) {
        log.info("导出记录, domainId={}, keyword={}, status={}, format={}", domainId, keyword, status, format);
        List<MdmRecord> records = mdmRecordDao.findRecords(domainId, keyword, status, null);
        String fmt = (format == null || format.trim().isEmpty()) ? "json" : format.trim().toLowerCase();
        Map<String, Object> result = new HashMap<>();
        if ("csv".equals(fmt)) {
            StringBuilder sb = new StringBuilder();
            sb.append("id,domainId,recordCode,recordName,status,isGolden,source,createTime,updateTime\n");
            for (MdmRecord r : records) {
                sb.append(csv(r.getId())).append(',')
                  .append(csv(r.getDomainId())).append(',')
                  .append(csv(r.getRecordCode())).append(',')
                  .append(csv(r.getRecordName())).append(',')
                  .append(csv(r.getStatus())).append(',')
                  .append(csv(r.getIsGolden())).append(',')
                  .append(csv(r.getSource())).append(',')
                  .append(csv(r.getCreateTime())).append(',')
                  .append(csv(r.getUpdateTime())).append('\n');
            }
            result.put("format", "csv");
            result.put("content", sb.toString());
            result.put("rowCount", records.size());
            result.put("fileName", "mdm_export.csv");
        } else {
            result.put("format", "json");
            result.put("records", records);
            result.put("rowCount", records.size());
            result.put("fileName", "mdm_export.json");
        }
        return result;
    }

    @Override
    public byte[] exportCsv(Long domainId, String keyword, String status, Long tagId) {
        log.info("导出 CSV, domainId={}, keyword={}, status={}, tagId={}", domainId, keyword, status, tagId);
        List<MdmRecord> records = mdmRecordDao.findRecords(domainId, keyword, status, null);
        if (records == null) {
            records = Collections.emptyList();
        }
        // 按标签过滤（在内存里做：标签关联表与记录表跨表，一次性取 ID 集合更省）
        if (tagId != null) {
            List<Long> tagIds = mdmTagDao.findRecordIdsByTag(tagId);
            Set<Long> allow = new HashSet<>(tagIds == null ? Collections.emptyList() : tagIds);
            List<MdmRecord> filtered = new ArrayList<>();
            for (MdmRecord r : records) {
                if (r.getId() != null && allow.contains(r.getId())) {
                    filtered.add(r);
                }
            }
            records = filtered;
        }

        // 可见业务字段（IS_VISIBLE 为空视为可见，与录入表单口径一致）
        List<MdmAttributeDef> attrs = mdmDomainDao.findAttributesByDomainId(domainId);
        List<MdmAttributeDef> visible = new ArrayList<>();
        if (attrs != null) {
            for (MdmAttributeDef a : attrs) {
                Integer vis = a.getIsVisible();
                if (vis == null || vis == 1) {
                    visible.add(a);
                }
            }
        }
        visible.sort((a, b) -> {
            int sa = a.getSortOrder() == null ? 0 : a.getSortOrder();
            int sb = b.getSortOrder() == null ? 0 : b.getSortOrder();
            return Integer.compare(sa, sb);
        });

        StringBuilder sb = new StringBuilder();
        // UTF-8 BOM：Excel 直接双击打开时中文不乱码
        sb.append('\uFEFF');
        sb.append("编码,名称,状态,黄金记录,来源");
        for (MdmAttributeDef a : visible) {
            String head = a.getAttrName() != null && !a.getAttrName().trim().isEmpty()
                    ? a.getAttrName() : a.getAttrCode();
            sb.append(',').append(csv(head));
        }
        sb.append('\n');

        for (MdmRecord r : records) {
            sb.append(csv(r.getRecordCode())).append(',')
              .append(csv(r.getRecordName())).append(',')
              .append(csv(r.getStatus())).append(',')
              .append(csv(r.getIsGolden())).append(',')
              .append(csv(r.getSource()));
            Map<String, Object> vals = parseAttributes(r.getAttributesJson());
            for (MdmAttributeDef a : visible) {
                sb.append(',').append(csv(vals.get(a.getAttrCode())));
            }
            sb.append('\n');
        }
        byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        log.info("导出完成, 行数={}, 业务列={}, 字节={}", records.size(), visible.size(), bytes.length);
        return bytes;
    }

    /** 解析 attributesJson 为 Map；空或非法时返回空 Map */
    @SuppressWarnings("unchecked")
    private Map<String, Object> parseAttributes(String json) {
        if (json == null || json.trim().isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            return objectMapper.readValue(json, Map.class);
        } catch (Exception e) {
            log.warn("解析 attributesJson 失败: {}", json);
            return Collections.emptyMap();
        }
    }


    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAsGolden(Long id) {
        log.info("标记黄金记录, id={}", id);
        MdmRecord record = mdmRecordDao.findRecordById(id);
        if (record == null) {
            throw new IllegalArgumentException("记录不存在: " + id);
        }
        mdmRecordDao.markNotGoldenByDomain(record.getDomainId());
        mdmRecordDao.markGolden(id);
    }

    /**
     * 查重（2026-11-23 接入匹配规则）。
     *
     * <p>原实现硬编码阈值 0.85、只比对「编码 + 名称」两个字段，
     * 且 customMatches 恒为空 —— 匹配规则表配了参数但从未生效。
     * 现在按 DG_MDM_MATCH_RULE 的配置逐条打分：</p>
     * <ul>
     *   <li>matchAttributes：参与比对的字段（逗号分隔，支持 attributesJson 里的业务字段）</li>
     *   <li>weightConfig：字段权重（JSON），未配时按字段数均分</li>
     *   <li>ruleType：EXACT 要求全字段相等；FUZZY 用编辑距离相似度</li>
     *   <li>fuzzyThreshold / threshold：命中阈值，未配时 EXACT=1.0、FUZZY=0.85</li>
     *   <li>priority：数字小的先匹配，命中即止</li>
     * </ul>
     * <p>域内没有启用规则时，退化为内置默认规则（编码精确 + 名称模糊 0.85），
     * 保证未配置规则时查重仍可用。</p>
     */
    @Override
    public Map<String, Object> findDuplicates(Long recordId) {
        log.debug("查询重复记录, recordId={}", recordId);
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> exact = new ArrayList<>();
        List<Map<String, Object>> fuzzy = new ArrayList<>();
        List<Map<String, Object>> custom = new ArrayList<>();

        MdmRecord target = mdmRecordDao.findRecordById(recordId);
        if (target == null) {
            result.put("hasDuplicates", false);
            result.put("totalCount", 0);
            result.put("exactMatches", exact);
            result.put("fuzzyMatches", fuzzy);
            result.put("customMatches", custom);
            return result;
        }

        List<MdmMatchRule> rules = loadEnabledRules(target.getDomainId());
        List<MdmRecord> all = mdmRecordDao.findRecords(target.getDomainId(), null, null, null);
        if (all == null) {
            all = Collections.emptyList();
        }

        for (MdmRecord r : all) {
            if (r.getId() == null || r.getId().equals(target.getId())) {
                continue;
            }
            RuleHit hit = bestMatch(target, r, rules);
            if (hit == null) {
                continue;
            }
            String type = hit.rule.getRuleType() == null ? "FUZZY" : hit.rule.getRuleType().toUpperCase();
            Map<String, Object> item = buildMatch(r, round2(hit.score), type, hit.rule.getRuleName());
            if ("EXACT".equals(type)) {
                exact.add(item);
            } else if ("CUSTOM".equals(type)) {
                custom.add(item);
            } else {
                fuzzy.add(item);
            }
        }

        int total = exact.size() + fuzzy.size() + custom.size();
        result.put("hasDuplicates", total > 0);
        result.put("totalCount", total);
        result.put("ruleCount", rules.size());
        result.put("exactMatches", exact);
        result.put("fuzzyMatches", fuzzy);
        result.put("customMatches", custom);
        log.info("查重完成, recordCode={}, 规则数={}, 命中={}", target.getRecordCode(), rules.size(), total);
        return result;
    }

    /** 单条候选命中的规则与得分 */
    private static class RuleHit {
        final MdmMatchRule rule;
        final double score;
        RuleHit(MdmMatchRule rule, double score) {
            this.rule = rule;
            this.score = score;
        }
    }

    /** 加载域内启用的匹配规则（按 priority 升序）；无规则时给内置默认 */
    private List<MdmMatchRule> loadEnabledRules(Long domainId) {
        List<MdmMatchRule> raw = mdmMatchRuleDao.findRulesByDomainId(domainId);
        List<MdmMatchRule> enabled = new ArrayList<>();
        if (raw != null) {
            for (MdmMatchRule r : raw) {
                String en = r.getEnabled();
                if (en == null || "Y".equalsIgnoreCase(en) || "1".equals(en) || "TRUE".equalsIgnoreCase(en)) {
                    enabled.add(r);
                }
            }
        }
        enabled.sort((a, b) -> {
            int pa = a.getPriority() == null ? 100 : a.getPriority();
            int pb = b.getPriority() == null ? 100 : b.getPriority();
            return Integer.compare(pa, pb);
        });
        if (enabled.isEmpty()) {
            MdmMatchRule codeRule = new MdmMatchRule();
            codeRule.setRuleName("内置默认规则（编码精确）");
            codeRule.setRuleType("EXACT");
            codeRule.setMatchAttributes("recordCode");
            codeRule.setPriority(0);
            enabled.add(codeRule);

            MdmMatchRule nameRule = new MdmMatchRule();
            nameRule.setRuleName("内置默认规则（名称模糊 0.85）");
            nameRule.setRuleType("FUZZY");
            nameRule.setMatchAttributes("recordName");
            nameRule.setFuzzyThreshold(0.85);
            nameRule.setPriority(1);
            enabled.add(nameRule);
        }
        return enabled;
    }

    /** 按规则优先级依次比对，命中第一条即返回 */
    private RuleHit bestMatch(MdmRecord a, MdmRecord b, List<MdmMatchRule> rules) {
        for (MdmMatchRule rule : rules) {
            double score = scoreByRule(a, b, rule);
            if (score >= thresholdOf(rule) - 1e-9) {
                return new RuleHit(rule, score);
            }
        }
        return null;
    }

    /** 按单条规则计算加权相似度 */
    private double scoreByRule(MdmRecord a, MdmRecord b, MdmMatchRule rule) {
        List<String> attrs = splitAttrs(rule.getMatchAttributes());
        if (attrs.isEmpty()) {
            attrs = Arrays.asList("recordCode", "recordName");
        }
        Map<String, Double> weights = parseWeights(rule.getWeightConfig());
        boolean isExact = "EXACT".equalsIgnoreCase(rule.getRuleType());

        double sum = 0;
        double totalW = 0;
        for (String attr : attrs) {
            String va = fieldValue(a, attr);
            String vb = fieldValue(b, attr);
            Double w = weights.get(attr);
            double weight = w != null ? w : (weights.isEmpty() ? 1.0 : 0.0);
            if (weight == 0) {
                continue;
            }
            double sim;
            if (isExact) {
                sim = (va != null && va.equals(vb)) ? 1.0 : 0.0;
            } else {
                sim = similarity(va, vb);
            }
            sum += sim * weight;
            totalW += weight;
        }
        return totalW > 0 ? sum / totalW : 0;
    }

    /** 规则阈值：EXACT 必须全等；FUZZY 优先 fuzzyThreshold，其次 threshold，兜底 0.85 */
    private double thresholdOf(MdmMatchRule rule) {
        if ("EXACT".equalsIgnoreCase(rule.getRuleType())) {
            return 1.0;
        }
        if (rule.getFuzzyThreshold() != null) {
            return rule.getFuzzyThreshold();
        }
        if (rule.getThreshold() != null) {
            return rule.getThreshold();
        }
        return 0.85;
    }

    /** 逗号分隔的字段清单 */
    private List<String> splitAttrs(String raw) {
        List<String> out = new ArrayList<>();
        if (raw == null || raw.trim().isEmpty()) {
            return out;
        }
        for (String p : raw.split(",")) {
            String t = p.trim();
            if (!t.isEmpty()) {
                out.add(t);
            }
        }
        return out;
    }

    /** 解析权重 JSON；解析失败返回空 Map（退化为均分） */
    @SuppressWarnings("unchecked")
    private Map<String, Double> parseWeights(String json) {
        Map<String, Double> out = new HashMap<>();
        if (json == null || json.trim().isEmpty()) {
            return out;
        }
        try {
            Map<String, Object> m = objectMapper.readValue(json, Map.class);
            for (Map.Entry<String, Object> e : m.entrySet()) {
                try {
                    out.put(e.getKey(), Double.parseDouble(String.valueOf(e.getValue())));
                } catch (NumberFormatException ignore) {
                    // 非数字权重忽略
                }
            }
        } catch (Exception e) {
            log.warn("解析 weightConfig 失败，按均分处理: {}", json);
        }
        return out;
    }

    /** 取字段值：内置字段直接取，其余从 attributesJson 里取 */
    private String fieldValue(MdmRecord r, String attr) {
        if (r == null || attr == null) {
            return null;
        }
        switch (attr) {
            case "recordCode":
                return r.getRecordCode();
            case "recordName":
                return r.getRecordName();
            case "source":
                return r.getSource();
            default:
                break;
        }
        String json = r.getAttributesJson();
        if (json == null || json.trim().isEmpty()) {
            return null;
        }
        try {
            Map<?, ?> m = objectMapper.readValue(json, Map.class);
            Object v = m.get(attr);
            return v == null ? null : String.valueOf(v);
        } catch (Exception e) {
            return null;
        }
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }


    @Override
    public List<MdmRecord> findGoldenRecords(Long domainId) {
        log.debug("查询黄金记录, domainId={}", domainId);
        List<MdmRecord> list = mdmRecordDao.findGoldenRecordsByDomain(domainId);
        return list != null ? list : Collections.emptyList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void mergeRecords(Map<String, Object> params) {
        Long sourceId = toLong(params.get("sourceRecordId"));
        Long targetId = toLong(params.get("targetRecordId"));
        if (sourceId == null || targetId == null) {
            throw new IllegalArgumentException("源记录和目标记录不能为空");
        }
        log.info("合并记录, sourceId={}, targetId={}", sourceId, targetId);
        MdmRecord target = mdmRecordDao.findRecordById(targetId);
        if (target == null) {
            throw new IllegalArgumentException("目标记录不存在: " + targetId);
        }
        markAsGolden(targetId);
        // 2026-11-23：改为软删除（写 MERGED_INTO），不再物理删除源记录。
        // 原实现 deleteRecord 会让合并不可追溯、不可撤销，且 SOURCE_RECORD_IDS 始终为空。
        mdmRecordDao.markMerged(sourceId, targetId);

        MdmMergeLog mergeLog = new MdmMergeLog();
        mergeLog.setRecordId(targetId);
        mergeLog.setMergeType(str(params.get("mergeType"), "MERGE"));
        mergeLog.setSourceRecordId(sourceId);
        mergeLog.setTargetRecordId(targetId);
        // 2026-12-01：合并人不再兜底 admin，改由后端从登录上下文取
        mergeLog.setMergeUser(MdmUserContext.currentUserOrDefault(str(params.get("operator"))));
        // 2026-12-01：合并日志同样写审计字段
        mergeLog.setCreateBy(mergeLog.getMergeUser());
        mergeLog.setUpdateBy(mergeLog.getMergeUser());
        mergeLog.setDescription(str(params.get("resolutionJson"), null));
        mdmRecordDao.insertMergeLog(mergeLog);
    }

    @Override
    public List<MdmRecordVersion> getVersionHistory(Long recordId) {
        log.debug("查询版本历史, recordId={}", recordId);
        List<MdmRecordVersion> list = mdmRecordDao.findVersionsByRecordId(recordId);
        return list != null ? list : Collections.emptyList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rollbackToVersion(Long recordId, Integer targetVersion) {
        log.info("回滚记录, recordId={}, targetVersion={}", recordId, targetVersion);
        MdmRecord current = mdmRecordDao.findRecordById(recordId);
        if (current == null) {
            throw new IllegalArgumentException("记录不存在: " + recordId);
        }
        List<MdmRecordVersion> versions = mdmRecordDao.findVersionsByRecordId(recordId);
        MdmRecordVersion target = null;
        for (MdmRecordVersion v : versions) {
            if (v.getVersionNo() != null && v.getVersionNo().equals(targetVersion)) {
                target = v;
                break;
            }
        }
        if (target == null) {
            throw new IllegalArgumentException("目标版本不存在: " + targetVersion);
        }
        MdmRecord snapshot = parseRecord(target.getRecordData());
        if (snapshot == null) {
            throw new IllegalArgumentException("版本数据为空");
        }
        snapshot.setId(recordId);
        snapshotVersion(current, "ROLLBACK", MdmUserContext.currentUser(), "回滚到版本 " + targetVersion);
        mdmRecordDao.updateRecord(snapshot);
    }

    @Override
    public List<MdmMergeLog> getMergeHistory(Long recordId) {
        log.debug("查询合并历史, recordId={}", recordId);
        List<MdmMergeLog> list = mdmRecordDao.findMergeLogsByRecordId(recordId);
        return list != null ? list : Collections.emptyList();
    }

    @Override
    public void distribute(Long recordId, String action) {
        log.info("分发记录, recordId={}, action={}", recordId, action);
        MdmRecord record = mdmRecordDao.findRecordById(recordId);
        if (record == null) {
            throw new IllegalArgumentException("记录不存在: " + recordId);
        }
        // 实际推送逻辑由分发配置模块（MdmDistribution）负责，这里仅做存在性校验。
    }

    // ==================== 私有辅助方法 ====================

    private void snapshotVersion(MdmRecord record, String changeType, String changeUser, String description) {
        int nextNo = 1;
        List<MdmRecordVersion> versions = mdmRecordDao.findVersionsByRecordId(record.getId());
        for (MdmRecordVersion v : versions) {
            if (v.getVersionNo() != null && v.getVersionNo() >= nextNo) {
                nextNo = v.getVersionNo() + 1;
            }
        }
        MdmRecordVersion version = new MdmRecordVersion();
        version.setRecordId(record.getId());
        version.setVersionNo(nextNo);
        version.setRecordData(toJson(record));
        version.setChangeType(changeType);
        version.setChangeUser(changeUser);
        version.setDescription(description);
        // 2026-12-01：版本表也有 CREATE_BY/UPDATE_BY，与 CHANGE_USER 同步写入
        version.setCreateBy(changeUser);
        version.setUpdateBy(changeUser);
        mdmRecordDao.insertVersion(version);
    }

    private Map<String, Object> buildMatch(MdmRecord record, double similarity, String matchType, String ruleName) {
        Map<String, Object> match = new HashMap<>();
        match.put("record", record);
        match.put("similarity", similarity);
        match.put("matchType", matchType);
        match.put("ruleName", ruleName);
        return match;
    }

    private Map<String, Object> failEntry(Map<String, Object> row, String reason) {
        Map<String, Object> entry = new HashMap<>();
        entry.put("row", row);
        entry.put("reason", reason);
        return entry;
    }

    private String toJson(Object obj) {
        try {
            return MAPPER.writeValueAsString(obj);
        } catch (Exception e) {
            log.warn("序列化记录失败: {}", e.getMessage());
            return null;
        }
    }

    private MdmRecord parseRecord(String json) {
        if (json == null || json.trim().isEmpty()) {
            return null;
        }
        try {
            return MAPPER.readValue(json, MdmRecord.class);
        } catch (Exception e) {
            log.warn("反序列化记录失败: {}", e.getMessage());
            return null;
        }
    }

    private double similarity(String a, String b) {
        if (a == null || b == null) {
            return 0;
        }
        if (a.equals(b)) {
            return 1.0;
        }
        int n = a.length();
        int m = b.length();
        int[][] dp = new int[n + 1][m + 1];
        for (int i = 0; i <= n; i++) {
            dp[i][0] = i;
        }
        for (int j = 0; j <= m; j++) {
            dp[0][j] = j;
        }
        for (int i = 1; i <= n; i++) {
            for (int j = 1; j <= m; j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                dp[i][j] = Math.min(Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + cost);
            }
        }
        int dist = dp[n][m];
        int max = Math.max(n, m);
        return max == 0 ? 1.0 : 1.0 - (double) dist / max;
    }

    private String csv(Object value) {
        String s = value == null ? "" : String.valueOf(value);
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            s = "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    private String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private String str(Object value, String defaultVal) {
        String s = str(value);
        return (s == null || s.trim().isEmpty()) ? defaultVal : s;
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Long.valueOf(value.toString().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
