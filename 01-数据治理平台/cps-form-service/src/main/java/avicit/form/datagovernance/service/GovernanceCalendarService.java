package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.dto.GovernanceEventCreateRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 治理日历服务
 * 提供治理事件按月查询、即将到期事件查询、事件创建与删除功能，
 * 以及各模块事件自动同步（syncEvent）入口。
 *
 * <p>数据来源为 DG_GOVERNANCE_CALENDAR 表（V3.9.7 新增），
 * 若表不存在则返回空列表。</p>
 *
 * @author datagovernance Team
 * @since V3.8.0
 */
@Service
@DS("lcqd")
public class GovernanceCalendarService {

    private static final Logger log = LoggerFactory.getLogger(GovernanceCalendarService.class);
    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ========== 事件类型常量 ==========
    public static final String ET_QUALITY_CHECK = "QUALITY_CHECK";
    public static final String ET_DATA_AUDIT = "DATA_AUDIT";
    public static final String ET_BACKUP = "BACKUP";
    public static final String ET_CLEANUP = "CLEANUP";
    public static final String ET_GOVERNANCE_REVIEW = "GOVERNANCE_REVIEW";
    public static final String ET_STRUCTURE_CHANGE = "STRUCTURE_CHANGE";
    public static final String ET_STANDARD_CHANGE = "STANDARD_CHANGE";
    public static final String ET_CLASSIFICATION_SCAN = "CLASSIFICATION_SCAN";
    public static final String ET_SECURITY_ALERT = "SECURITY_ALERT";
    public static final String ET_OTHER = "OTHER";

    // ========== 来源模块常量 ==========
    public static final String SM_QUALITY = "QUALITY";
    public static final String SM_SECURITY = "SECURITY";
    public static final String SM_METADATA = "METADATA";
    public static final String SM_STANDARD = "STANDARD";
    public static final String SM_CLASSIFICATION = "CLASSIFICATION";
    public static final String SM_OPERATION = "OPERATION";
    public static final String SM_GOVERNANCE = "GOVERNANCE";

    // ========== 状态常量 ==========
    public static final String ST_PENDING = "PENDING";
    public static final String ST_SCHEDULED = "SCHEDULED";
    public static final String ST_IN_PROGRESS = "IN_PROGRESS";
    public static final String ST_COMPLETED = "COMPLETED";
    public static final String ST_CANCELLED = "CANCELLED";

    @Autowired(required = false)
    private JdbcTemplate jdbcTemplate;

    // ============================================================
    // 查询类方法
    // ============================================================

    /**
     * 获取指定月份的治理事件
     */
    public List<Map<String, Object>> getEventsByMonth(int year, int month) {
        log.info("获取治理日历事件: year={}, month={}", year, month);
        if (jdbcTemplate == null) {
            return new ArrayList<>();
        }
        try {
            String prefix = String.format("%04d-%02d", year, month);
            String sql = "SELECT ID AS \"id\", TITLE AS \"title\", DESCRIPTION AS \"description\", "
                    + "EVENT_TYPE AS \"eventType\", "
                    + "TO_CHAR(START_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"startTime\", "
                    + "TO_CHAR(END_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"endTime\", "
                    + "OWNER AS \"owner\", STATUS AS \"status\", RELATED_TABLE AS \"relatedTable\", "
                    + "SOURCE_MODULE AS \"sourceModule\", SOURCE_ID AS \"sourceId\", "
                    + "TO_CHAR(CREATE_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"createdAt\", "
                    + "TO_CHAR(UPDATE_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"updatedAt\" "
                    + "FROM DG_GOVERNANCE_CALENDAR "
                    + "WHERE TO_CHAR(START_TIME, 'YYYY-MM') = ? ORDER BY START_TIME";
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, prefix);
            // 兼容前端 eventDate / eventTime 字段
            for (Map<String, Object> row : rows) {
                String st = (String) row.get("startTime");
                if (st != null && st.length() >= 10) {
                    row.put("eventDate", st.substring(0, 10));
                    row.put("eventTime", st);
                }
            }
            return rows;
        } catch (Exception e) {
            log.warn("查询治理日历事件失败（表 DG_GOVERNANCE_CALENDAR 可能不存在）: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * 获取接下来 N 天内的待执行事件
     */
    public List<Map<String, Object>> getUpcomingEvents(int days) {
        log.info("获取即将到期的治理事件: days={}", days);
        if (jdbcTemplate == null) {
            return new ArrayList<>();
        }
        try {
            String sql = "SELECT ID AS \"id\", TITLE AS \"title\", DESCRIPTION AS \"description\", "
                    + "EVENT_TYPE AS \"eventType\", "
                    + "TO_CHAR(START_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"startTime\", "
                    + "TO_CHAR(END_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"endTime\", "
                    + "OWNER AS \"owner\", STATUS AS \"status\", RELATED_TABLE AS \"relatedTable\", "
                    + "SOURCE_MODULE AS \"sourceModule\", SOURCE_ID AS \"sourceId\", "
                    + "TO_CHAR(CREATE_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"createdAt\", "
                    + "TO_CHAR(UPDATE_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"updatedAt\" "
                    + "FROM DG_GOVERNANCE_CALENDAR "
                    + "WHERE START_TIME > SYSDATE AND START_TIME < SYSDATE + ? "
                    + "AND STATUS NOT IN ('COMPLETED', 'CANCELLED') ORDER BY START_TIME";
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, days);
            for (Map<String, Object> row : rows) {
                String st = (String) row.get("startTime");
                if (st != null && st.length() >= 10) {
                    row.put("eventDate", st.substring(0, 10));
                    row.put("eventTime", st);
                }
            }
            return rows;
        } catch (Exception e) {
            log.warn("查询即将到期事件失败: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    // ============================================================
    // 自动同步入口（各模块调用此方法）
    // ============================================================

    /**
     * 同步治理事件（各模块统一调用入口）。
     * <p>基于 sourceModule + sourceId 去重：若已存在则更新，不存在则插入。</p>
     *
     * @param eventType    事件类型（见 ET_* 常量）
     * @param title        事件标题
     * @param description  事件描述
     * @param startTime    开始时间（格式 yyyy-MM-dd HH:mm:ss，或 LocalDateTime）
     * @param endTime      结束时间（可为空）
     * @param owner        负责人
     * @param status       状态（见 ST_* 常量）
     * @param relatedTable 关联表名
     * @param sourceModule 来源模块（见 SM_* 常量）
     * @param sourceId     来源记录ID（对应来源模块的业务主键）
     * @return 同步后的事件ID，失败返回 null
     */
    @Transactional(rollbackFor = Exception.class)
    public Long syncEvent(String eventType, String title, String description,
                          Object startTime, Object endTime, String owner,
                          String status, String relatedTable, String sourceModule, Long sourceId) {
        if (jdbcTemplate == null) {
            log.warn("JdbcTemplate 未注入，跳过治理事件同步: {}", title);
            return null;
        }
        try {
            String st = formatTime(startTime);
            String et = formatTime(endTime);
            if (st == null) {
                st = LocalDateTime.now().format(DTF);
            }
            if (et == null) {
                et = LocalDateTime.now().plusHours(1).format(DTF);
            }
            String evtType = (eventType != null) ? eventType : ET_OTHER;
            String evtTitle = (title != null && !title.isEmpty()) ? title : "未命名治理事件";
            String evtDesc = (description != null) ? description : "";
            String evtOwner = (owner != null) ? owner : "admin";
            String evtStatus = (status != null) ? status : ST_SCHEDULED;
            String evtTable = relatedTable;

            // 去重：若 sourceModule + sourceId 已存在则 UPDATE，否则 INSERT
            if (sourceModule != null && sourceId != null) {
                Integer count = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM DG_GOVERNANCE_CALENDAR WHERE SOURCE_MODULE = ? AND SOURCE_ID = ?",
                        Integer.class, sourceModule, sourceId);
                if (count != null && count > 0) {
                    jdbcTemplate.update(
                            "UPDATE DG_GOVERNANCE_CALENDAR SET TITLE=?, DESCRIPTION=?, EVENT_TYPE=?, "
                                    + "START_TIME=TO_DATE(?,'YYYY-MM-DD HH24:MI:SS'), "
                                    + "END_TIME=TO_DATE(?,'YYYY-MM-DD HH24:MI:SS'), "
                                    + "OWNER=?, STATUS=?, RELATED_TABLE=?, UPDATE_TIME=SYSDATE "
                                    + "WHERE SOURCE_MODULE=? AND SOURCE_ID=?",
                            evtTitle, evtDesc, evtType, st, et, evtOwner, evtStatus, evtTable,
                            sourceModule, sourceId);
                    // 查询更新后的ID
                    return jdbcTemplate.queryForObject(
                            "SELECT ID FROM DG_GOVERNANCE_CALENDAR WHERE SOURCE_MODULE=? AND SOURCE_ID=?",
                            Long.class, sourceModule, sourceId);
                }
            }

            // 插入新事件
            jdbcTemplate.update(
                    "INSERT INTO DG_GOVERNANCE_CALENDAR (ID, TITLE, DESCRIPTION, EVENT_TYPE, "
                            + "START_TIME, END_TIME, OWNER, STATUS, RELATED_TABLE, "
                            + "SOURCE_MODULE, SOURCE_ID, CREATE_TIME, UPDATE_TIME) "
                            + "VALUES (SEQ_DG_GOVERNANCE_CALENDAR.NEXTVAL, ?, ?, ?, "
                            + "TO_DATE(?,'YYYY-MM-DD HH24:MI:SS'), TO_DATE(?,'YYYY-MM-DD HH24:MI:SS'), "
                            + "?, ?, ?, ?, ?, SYSDATE, SYSDATE)",
                    evtTitle, evtDesc, evtType, st, et, evtOwner, evtStatus, evtTable,
                    sourceModule, sourceId);

            return jdbcTemplate.queryForObject("SELECT SEQ_DG_GOVERNANCE_CALENDAR.CURRVAL FROM DUAL", Long.class);
        } catch (Exception e) {
            log.warn("同步治理事件失败（表 DG_GOVERNANCE_CALENDAR 可能不存在）: {}", e.getMessage());
            return null;
        }
    }

    // ============================================================
    // 原有方法（向后兼容）
    // ============================================================

    /**
     * 创建治理事件（手动创建入口）
     */
    public Map<String, Object> createEvent(Map<String, Object> params) {
        log.info("创建治理事件: {}", params);
        if (jdbcTemplate == null) {
            return new HashMap<>();
        }
        try {
            String st = params.get("startTime") != null
                    ? String.valueOf(params.get("startTime"))
                    : LocalDateTime.now().format(DTF);
            String et = params.get("endTime") != null
                    ? String.valueOf(params.get("endTime"))
                    : LocalDateTime.now().plusHours(2).format(DTF);

            jdbcTemplate.update(
                    "INSERT INTO DG_GOVERNANCE_CALENDAR (ID, TITLE, DESCRIPTION, EVENT_TYPE, "
                            + "START_TIME, END_TIME, OWNER, STATUS, RELATED_TABLE, "
                            + "SOURCE_MODULE, SOURCE_ID, CREATE_TIME, UPDATE_TIME) "
                            + "VALUES (SEQ_DG_GOVERNANCE_CALENDAR.NEXTVAL, ?, ?, ?, "
                            + "TO_DATE(?,'YYYY-MM-DD HH24:MI:SS'), TO_DATE(?,'YYYY-MM-DD HH24:MI:SS'), "
                            + "?, 'PENDING', ?, ?, ?, SYSDATE, SYSDATE)",
                    params.getOrDefault("title", "未命名事件"),
                    params.getOrDefault("description", ""),
                    params.getOrDefault("eventType", "GOVERNANCE_REVIEW"),
                    st, et,
                    params.getOrDefault("owner", "admin"),
                    params.get("relatedTable"),
                    params.get("sourceModule"),
                    params.get("sourceId"));

            String querySql = "SELECT ID AS \"id\", TITLE AS \"title\", DESCRIPTION AS \"description\", "
                    + "EVENT_TYPE AS \"eventType\", "
                    + "TO_CHAR(START_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"startTime\", "
                    + "TO_CHAR(END_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"endTime\", "
                    + "OWNER AS \"owner\", STATUS AS \"status\", RELATED_TABLE AS \"relatedTable\", "
                    + "SOURCE_MODULE AS \"sourceModule\", SOURCE_ID AS \"sourceId\", "
                    + "TO_CHAR(CREATE_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"createdAt\", "
                    + "TO_CHAR(UPDATE_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"updatedAt\" "
                    + "FROM DG_GOVERNANCE_CALENDAR WHERE ID = (SELECT MAX(ID) FROM DG_GOVERNANCE_CALENDAR)";
            List<Map<String, Object>> list = jdbcTemplate.queryForList(querySql);
            return list.isEmpty() ? new HashMap<>() : list.get(0);
        } catch (Exception e) {
            log.warn("创建治理事件失败: {}", e.getMessage());
            return new HashMap<>();
        }
    }

    /**
     * 删除治理事件
     */
    public boolean deleteEvent(Long id) {
        log.info("删除治理事件: id={}", id);
        if (jdbcTemplate == null) {
            return false;
        }
        try {
            int rows = jdbcTemplate.update("DELETE FROM DG_GOVERNANCE_CALENDAR WHERE ID = ?", id);
            return rows > 0;
        } catch (Exception e) {
            log.warn("删除治理事件失败: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 创建治理事件（DTO 重载）
     */
    public Map<String, Object> createEvent(GovernanceEventCreateRequest request) {
        Map<String, Object> params = new HashMap<>();
        if (request != null) {
            params.put("eventType", request.getEventType());
            params.put("title", request.getTitle());
            params.put("startTime", request.getEventDate());
            params.put("description", request.getDescription());
            params.put("owner", request.getOrgCode());
            params.put("sourceId", request.getRelatedObjectId());
        }
        return createEvent(params);
    }

    // ============================================================
    // 私有工具
    // ============================================================

    private String formatTime(Object val) {
        if (val == null) return null;
        if (val instanceof LocalDateTime) {
            return ((LocalDateTime) val).format(DTF);
        }
        if (val instanceof java.util.Date) {
            return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format((java.util.Date) val);
        }
        String s = String.valueOf(val).trim();
        if (s.isEmpty()) return null;
        // 若只有日期（yyyy-MM-dd），补 00:00:00
        if (s.length() == 10) {
            return s + " 00:00:00";
        }
        return s;
    }
}
