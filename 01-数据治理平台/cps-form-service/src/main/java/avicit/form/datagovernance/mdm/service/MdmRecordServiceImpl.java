package avicit.form.datagovernance.mdm.service;

import avicit.form.datagovernance.mdm.dao.MdmRecordDao;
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
import java.util.Collections;
import java.util.HashMap;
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

    @Override
    public List<MdmRecord> listRecords(Long domainId, String keyword, String status) {
        log.debug("查询记录列表, domainId={}, keyword={}, status={}", domainId, keyword, status);
        List<MdmRecord> list = mdmRecordDao.findRecords(domainId, keyword, status);
        return list != null ? list : Collections.emptyList();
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
        mdmRecordDao.insertRecord(record);
        snapshotVersion(record, "CREATE", "admin", "创建记录");
        return record;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MdmRecord updateRecord(MdmRecord record) {
        log.info("更新记录, id={}", record.getId());
        MdmRecord old = mdmRecordDao.findRecordById(record.getId());
        if (old != null) {
            snapshotVersion(old, "UPDATE", "admin", "更新记录");
        }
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
        List<MdmRecord> records = mdmRecordDao.findRecords(domainId, keyword, status);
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

    @Override
    public Map<String, Object> findDuplicates(Long recordId) {
        log.debug("查询重复记录, recordId={}", recordId);
        Map<String, Object> result = new HashMap<>();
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

        List<MdmRecord> all = mdmRecordDao.findRecords(target.getDomainId(), null, null);
        for (MdmRecord r : all) {
            if (r.getId().equals(target.getId())) {
                continue;
            }
            if (target.getRecordCode() != null && target.getRecordCode().equals(r.getRecordCode())) {
                exact.add(buildMatch(r, 1.0, "EXACT", "编码精确匹配"));
            } else if (target.getRecordName() != null
                    && r.getRecordName() != null
                    && similarity(target.getRecordName(), r.getRecordName()) >= 0.85) {
                fuzzy.add(buildMatch(r, similarity(target.getRecordName(), r.getRecordName()), "FUZZY", "名称模糊匹配"));
            }
        }

        int total = exact.size() + fuzzy.size() + custom.size();
        result.put("hasDuplicates", total > 0);
        result.put("totalCount", total);
        result.put("exactMatches", exact);
        result.put("fuzzyMatches", fuzzy);
        result.put("customMatches", custom);
        return result;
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
        mdmRecordDao.deleteRecord(sourceId);

        MdmMergeLog mergeLog = new MdmMergeLog();
        mergeLog.setRecordId(targetId);
        mergeLog.setMergeType(str(params.get("mergeType"), "MERGE"));
        mergeLog.setSourceRecordId(sourceId);
        mergeLog.setTargetRecordId(targetId);
        mergeLog.setMergeUser(str(params.get("operator"), "admin"));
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
        snapshotVersion(current, "ROLLBACK", "admin", "回滚到版本 " + targetVersion);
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
