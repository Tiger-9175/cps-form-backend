package avicit.form.resultshare.service;

import avicit.form.resultshare.common.ResultShareException;
import avicit.form.resultshare.common.ResultSyncSqlGuard;
import avicit.form.resultshare.dto.ResultSyncColumnMeta;
import avicit.form.resultshare.entity.ResultFieldDef;
import avicit.form.resultshare.entity.ResultSyncConfig;
import avicit.form.resultshare.entity.ResultSyncMapping;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 数据同步 SQL 生成器。
 *
 * <p>本类是「用 SQL 搬运」的核心：所有语句都以管理员配置的源 SQL 为<b>内联视图</b>，
 * 与目标表同库同事务执行。生成的四条语句对应一次批次：</p>
 * <ol>
 *   <li>{@link #buildCursor} 取本批游标（最多 N 行），决定"这一次处理哪些行"；</li>
 *   <li>{@link #buildInsert} 主表新增（{@code INSERT ... SELECT ... WHERE NOT EXISTS}）；</li>
 *   <li>{@link #buildUpdate} 主表更新（{@code MERGE ... WHEN MATCHED UPDATE}，指纹无变化不写）；</li>
 *   <li>{@link #buildDeleteValues} + {@link #buildInsertValues} 重建映射字段的 EAV 值。</li>
 * </ol>
 *
 * <h3>三条不可违背的约定</h3>
 * <ul>
 *   <li><b>只用 INSERT / MERGE，不用 INSERT-SELECT 直插 EAV 的 UNPIVOT</b>：EAV 用
 *       {@code CROSS JOIN 映射定义 + CASE} 展开，一条语句写完，源只扫一次；</li>
 *   <li><b>值表只删映射内的 fieldKey</b>：人工字段的行永不被触碰；</li>
 *   <li><b>不在 SQL 里算 SEARCH_TEXT</b>：由 Java 按"完整值集"重算，避免抹掉人工补填字段。</li>
 * </ul>
 *
 * <p>所有值一律用 {@code ?} 绑定；只有标识符（列名、fieldKey）拼接，且列名必须来自列探查结果。</p>
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
@Component
public class ResultSyncSqlBuilder {

    /** EAV 值分组：文本类（TEXT/TEXTAREA/RICH_TEXT/SELECT/USER/ORG） */
    public static final String GROUP_TEXT = "TEXT";
    /** EAV 值分组：数值类 */
    public static final String GROUP_NUMBER = "NUMBER";
    /** EAV 值分组：日期类 */
    public static final String GROUP_DATE = "DATE";

    /** 指纹中每个列参与比对的字符数（控制拼接长度不超过 4000） */
    private static final int HASH_COLUMN_CHARS = 60;

    /** 与 RS_RECORD 列宽对齐 */
    private static final int W_CODE = 200;
    private static final int W_NAME = 500;
    private static final int W_YEAR = 8;
    private static final int W_OWNER = 200;

    // ==================== 游标 ====================

    /**
     * 生成批次游标 SQL：返回本批待处理行的外部主键与水位。
     *
     * <p>两种模式：</p>
     * <ul>
     *   <li><b>水位模式</b>（配置了增量列）：按 {@code (增量列, 主键)} 复合游标向后推进，
     *       保证每次点按钮都处理"新的一批"，不会永远取到同样的前 N 行；</li>
     *   <li><b>全量差集模式</b>（未配增量列）：与目标表左连接，只取"不存在或指纹变化"的行，
     *       此时 N 行作用在差异行上，不会空转。</li>
     * </ul>
     *
     * @param cfg      同步配置（{@code PK_EXPR} / {@code SOURCE_SQL} 已由保存时校验）
     * @param mappings 全部映射
     * @param columns  源列元数据（key 为大写列名）
     * @param limit    本批行数
     * @return SQL 与参数
     */
    public SqlBundle buildCursor(ResultSyncConfig cfg,
                                 List<ResultSyncMapping> mappings,
                                 Map<String, ResultSyncColumnMeta> columns,
                                 int limit) {
        String pkExpr = pkExpr(cfg);
        String watermarkColumn = trimToNull(cfg.getWatermarkColumn());

        Sql b = new Sql();
        if (watermarkColumn != null) {
            ResultSyncColumnMeta meta = meta(columns, watermarkColumn);
            String wmRef = ref(watermarkColumn);
            String wmText = watermarkTextExpr(wmRef, meta);

            b.raw("SELECT ").raw(pkExpr).raw(" AS EXT_ID, ").raw(wmText).raw(" AS WM");
            b.raw("  FROM ( ").raw(cfg.getSourceSql()).raw(" ) ").raw(ResultSyncSqlGuard.SOURCE_ALIAS);
            b.raw(" WHERE ").raw(pkExpr).raw(" IS NOT NULL AND ").raw(wmRef).raw(" IS NOT NULL");

            String lastWm = trimToNull(cfg.getLastWatermark());
            // ★ 复合游标第二维必须是"上次的外部主键"，不能用水位值：
            //   同一水位下可能多行，靠主键续传才能既不漏采也不重复。
            String lastExtId = trimToNull(cfg.getLastExternalId());
            if (lastWm != null) {
                b.raw("   AND ( ").raw(wmRef).raw(" > ").wmValue(lastWm, meta);
                b.raw("         OR ( ").raw(wmRef).raw(" = ").wmValue(lastWm, meta);
                b.raw("              AND ").raw(pkExpr).raw(" > ")
                        .p(lastExtId == null ? "" : lastExtId).raw(" ) )");
            }
            b.raw(" ORDER BY ").raw(wmRef).raw(", ").raw(pkExpr);
            b.raw(" FETCH FIRST ").raw(String.valueOf(limit)).raw(" ROWS ONLY");
        } else {
            b.raw("SELECT ").raw(pkExpr).raw(" AS EXT_ID, NULL AS WM");
            b.raw("  FROM ( ").raw(cfg.getSourceSql()).raw(" ) ").raw(ResultSyncSqlGuard.SOURCE_ALIAS);
            b.raw("  LEFT JOIN RS_RECORD R ON R.CATEGORY_ID = ").p(cfg.getCategoryId());
            b.raw("       AND R.EXTERNAL_ID = ").raw(pkExpr);
            b.raw(" WHERE ").raw(pkExpr).raw(" IS NOT NULL");

            String hash = hashExpr(mappings, columns);
            if (hash == null) {
                b.raw("   AND R.ID IS NULL");
            } else {
                b.raw("   AND (R.ID IS NULL OR R.EXTERNAL_HASH IS NULL OR R.EXTERNAL_HASH <> ")
                        .raw(hash).raw(")");
            }
            b.raw(" ORDER BY 1 FETCH FIRST ").raw(String.valueOf(limit)).raw(" ROWS ONLY");
        }
        return b.build();
    }

    // ==================== 主表新增 ====================

    /**
     * 生成主表新增 SQL：只插入"目标中还不存在"的外部主键行。
     *
     * <p>不写 {@code SEARCH_TEXT} / {@code TAGS_TEXT}（由执行引擎收尾时统一重算），
     * 不写 {@code TAGS}（多值字段禁止映射）。</p>
     *
     * @param cfg          同步配置
     * @param mappings     全部映射
     * @param columns      源列元数据
     * @param externalIds  本批外部主键
     * @param categoryCode 目标成果类型编码
     * @param operator     操作人
     * @return SQL 与参数
     */
    public SqlBundle buildInsert(ResultSyncConfig cfg,
                                 List<ResultSyncMapping> mappings,
                                 Map<String, ResultSyncColumnMeta> columns,
                                 List<String> externalIds,
                                 String categoryCode,
                                 String operator) {
        if (externalIds == null || externalIds.isEmpty()) {
            throw new ResultShareException("本批外部主键为空，无法生成新增语句");
        }
        String pkExpr = pkExpr(cfg);
        String hash = hashExpr(mappings, columns);
        String recordStatus = trimToNull(cfg.getRecordStatus());
        recordStatus = recordStatus == null ? "DRAFT" : recordStatus;

        Sql b = new Sql();
        b.raw("INSERT INTO RS_RECORD (ID, CATEGORY_ID, CATEGORY_CODE, RESULT_CODE, RESULT_NAME, YEAR_NO, "
                + "OWNER_USER, OWNER_ORG, TAGS_TEXT, SEARCH_TEXT, STATUS, DEL_FLAG, PUBLISH_TIME, "
                + "EXTERNAL_ID, EXTERNAL_HASH, SYNC_TIME, CREATE_TIME, UPDATE_TIME, CREATE_BY, UPDATE_BY) ");
        // ★ 冗余列由子查询 T 计算后再取出：外层 FROM 是 T，看不到内层的 RS_SRC 别名
        b.raw("SELECT SEQ_RS_RECORD.NEXTVAL, ").p(cfg.getCategoryId());
        b.raw(", ").p(categoryCode);
        b.raw(", T.F_CODE, T.F_NAME, T.F_YEAR, T.F_OWNER, T.F_ORG");
        b.raw(", NULL, NULL, ").p(recordStatus);
        b.raw(", '0', CASE WHEN ").p(recordStatus).raw(" = 'PUBLISHED' THEN SYSDATE END");
        b.raw(", T.EXT_ID, T.EXT_HASH, SYSDATE, SYSDATE, SYSDATE, ").p(operator).raw(", ").p(operator);
        b.raw("  FROM ( SELECT ").raw(pkExpr).raw(" AS EXT_ID, ").raw(hash == null ? "NULL" : hash)
                .raw(" AS EXT_HASH");
        b.raw(", ").raw(roleExpr("CODE", mappings, columns)).raw(" AS F_CODE");
        b.raw(", ").raw(roleExpr("NAME", mappings, columns)).raw(" AS F_NAME");
        b.raw(", ").raw(roleExpr("YEAR", mappings, columns)).raw(" AS F_YEAR");
        b.raw(", ").raw(roleExpr("OWNER", mappings, columns)).raw(" AS F_OWNER");
        b.raw(", ").raw(roleExpr("ORG", mappings, columns)).raw(" AS F_ORG");
        b.raw("           FROM ( ").raw(cfg.getSourceSql()).raw(" ) ").raw(ResultSyncSqlGuard.SOURCE_ALIAS);
        b.raw("          WHERE ").raw(pkExpr).raw(" IN (").in(externalIds).raw(") ) T");
        b.raw(" WHERE NOT EXISTS (SELECT 1 FROM RS_RECORD R WHERE R.CATEGORY_ID = ")
                .p(cfg.getCategoryId()).raw(" AND R.EXTERNAL_ID = T.EXT_ID)");
        return b.build();
    }

    // ==================== 主表更新 ====================

    /**
     * 生成主表更新 SQL（{@code MERGE ... WHEN MATCHED}）。
     *
     * <p>三个保护：① 只更新"指纹变化"的行；② 人工软删的记录（{@code DEL_FLAG='1'}）不再更新；
     * ③ 不改 {@code STATUS} / {@code DEL_FLAG} / {@code PUBLISH_TIME}——采集记录发布与否由人工决定。</p>
     *
     * @param cfg         同步配置
     * @param mappings    全部映射
     * @param columns     源列元数据
     * @param externalIds 本批外部主键
     * @param operator    操作人
     * @return SQL 与参数
     */
    public SqlBundle buildUpdate(ResultSyncConfig cfg,
                                 List<ResultSyncMapping> mappings,
                                 Map<String, ResultSyncColumnMeta> columns,
                                 List<String> externalIds,
                                 String operator) {
        if (externalIds == null || externalIds.isEmpty()) {
            throw new ResultShareException("本批外部主键为空，无法生成更新语句");
        }
        String pkExpr = pkExpr(cfg);
        String hash = hashExpr(mappings, columns);

        List<String> setClauses = new ArrayList<String>();
        if (findRole("CODE", mappings) != null) {
            setClauses.add("R.RESULT_CODE = SUBSTR(T.F_CODE,1," + W_CODE + ")");
        }
        if (findRole("NAME", mappings) != null) {
            setClauses.add("R.RESULT_NAME = SUBSTR(T.F_NAME,1," + W_NAME + ")");
        }
        if (findRole("YEAR", mappings) != null) {
            setClauses.add("R.YEAR_NO = SUBSTR(T.F_YEAR,1," + W_YEAR + ")");
        }
        if (findRole("OWNER", mappings) != null) {
            setClauses.add("R.OWNER_USER = SUBSTR(T.F_OWNER,1," + W_OWNER + ")");
        }
        if (findRole("ORG", mappings) != null) {
            setClauses.add("R.OWNER_ORG = SUBSTR(T.F_ORG,1," + W_OWNER + ")");
        }

        Sql b = new Sql();
        b.raw("MERGE INTO RS_RECORD R USING ( SELECT ").raw(pkExpr).raw(" AS EXT_ID, ")
                .raw(hash == null ? "NULL" : hash).raw(" AS EXT_HASH");
        if (findRole("CODE", mappings) != null) {
            b.raw(", ").raw(roleExpr("CODE", mappings, columns)).raw(" AS F_CODE");
        }
        if (findRole("NAME", mappings) != null) {
            b.raw(", ").raw(roleExpr("NAME", mappings, columns)).raw(" AS F_NAME");
        }
        if (findRole("YEAR", mappings) != null) {
            b.raw(", ").raw(roleExpr("YEAR", mappings, columns)).raw(" AS F_YEAR");
        }
        if (findRole("OWNER", mappings) != null) {
            b.raw(", ").raw(roleExpr("OWNER", mappings, columns)).raw(" AS F_OWNER");
        }
        if (findRole("ORG", mappings) != null) {
            b.raw(", ").raw(roleExpr("ORG", mappings, columns)).raw(" AS F_ORG");
        }
        b.raw("           FROM ( ").raw(cfg.getSourceSql()).raw(" ) ").raw(ResultSyncSqlGuard.SOURCE_ALIAS);
        b.raw("          WHERE ").raw(pkExpr).raw(" IN (").in(externalIds).raw(") ) T");
        b.raw(" ON (R.CATEGORY_ID = ").p(cfg.getCategoryId()).raw(" AND R.EXTERNAL_ID = T.EXT_ID)");
        b.raw(" WHEN MATCHED THEN UPDATE SET ");
        for (String s : setClauses) {
            b.raw(s).raw(", ");
        }
        b.raw("R.EXTERNAL_HASH = T.EXT_HASH, R.SYNC_TIME = SYSDATE, R.UPDATE_TIME = SYSDATE, R.UPDATE_BY = ")
                .p(operator);
        b.raw(" WHERE R.DEL_FLAG = '0'");
        if (hash != null) {
            b.raw(" AND (R.EXTERNAL_HASH IS NULL OR R.EXTERNAL_HASH <> T.EXT_HASH)");
        }
        return b.build();
    }

    // ==================== EAV 值重建 ====================

    /**
     * 生成「清理映射字段旧值」SQL。
     *
     * <p>只删 {@code FIELD_KEY IN (映射字段)} 且 {@code RESULT_ID IN (本批)}，
     * 人工维护字段的行完全不受影响。</p>
     *
     * @param categoryId 成果类型
     * @param fieldKeys  本次映射的字段键（非空）
     * @param resultIds  本批目标记录主键（非空）
     * @return SQL 与参数
     */
    public SqlBundle buildDeleteValues(Long categoryId, List<String> fieldKeys, List<Long> resultIds) {
        if (fieldKeys == null || fieldKeys.isEmpty() || resultIds == null || resultIds.isEmpty()) {
            throw new ResultShareException("清理参数为空");
        }
        Sql b = new Sql();
        b.raw("DELETE FROM RS_FIELD_VALUE WHERE CATEGORY_ID = ").p(categoryId);
        b.raw(" AND FIELD_KEY IN (").in(fieldKeys).raw(")");
        b.raw(" AND RESULT_ID IN (").in(resultIds).raw(")");
        return b.build();
    }

    /**
     * 生成「写入映射字段值」SQL（按值类型分成三组，保证 CASE 分支类型同构）。
     *
     * <p>形如：{@code INSERT ... SELECT ... FROM (源SQL) JOIN RS_RECORD R ON ... CROSS JOIN (映射定义) M}，
     * 一条语句完成"行 × 映射"展开，源只扫一次。</p>
     *
     * @param cfg         同步配置
     * @param group       同组映射（均已带 fieldKey）
     * @param groupKind   {@link #GROUP_TEXT} / {@link #GROUP_NUMBER} / {@link #GROUP_DATE}
     * @param columns     源列元数据
     * @param defMap      字段定义（key = fieldKey）
     * @param externalIds 本批外部主键
     * @return SQL 与参数
     */
    public SqlBundle buildInsertValues(ResultSyncConfig cfg,
                                       List<ResultSyncMapping> group,
                                       String groupKind,
                                       Map<String, ResultSyncColumnMeta> columns,
                                       Map<String, ResultFieldDef> defMap,
                                       List<String> externalIds) {
        if (group == null || group.isEmpty() || externalIds == null || externalIds.isEmpty()) {
            return null;
        }
        String pkExpr = pkExpr(cfg);

        StringBuilder textCase = new StringBuilder("CASE M.FIELD_KEY");
        StringBuilder numCase = new StringBuilder("CASE M.FIELD_KEY");
        StringBuilder dateCase = new StringBuilder("CASE M.FIELD_KEY");
        StringBuilder mappingRows = new StringBuilder();
        int added = 0;

        for (ResultSyncMapping m : group) {
            String fieldKey = m.getFieldKey();
            if (fieldKey == null) {
                continue;
            }
            ResultFieldDef def = defMap.get(fieldKey);
            if (def == null) {
                continue;
            }
            String column = m.getSourceColumn();
            ResultSyncColumnMeta meta = meta(columns, column);

            textCase.append(" WHEN '").append(fieldKey).append("' THEN ")
                    .append(textExpr(column, meta, def.getFieldType()));
            if (GROUP_NUMBER.equals(groupKind)) {
                numCase.append(" WHEN '").append(fieldKey).append("' THEN ")
                        .append(numExpr(column, meta));
            }
            if (GROUP_DATE.equals(groupKind)) {
                dateCase.append(" WHEN '").append(fieldKey).append("' THEN ")
                        .append(dateExpr(column, meta));
            }
            if (added > 0) {
                mappingRows.append(" UNION ALL ");
            }
            mappingRows.append("SELECT CAST('").append(fieldKey).append("' AS VARCHAR2(64)) AS FIELD_KEY, ")
                    .append("CAST('").append(def.getFieldType()).append("' AS VARCHAR2(32)) AS FIELD_TYPE FROM DUAL");
            added++;
        }
        if (added == 0) {
            return null;
        }
        textCase.append(" END");
        numCase.append(" END");
        dateCase.append(" END");

        String valueNum = GROUP_NUMBER.equals(groupKind) ? numCase.toString() : "NULL";
        String valueDate = GROUP_DATE.equals(groupKind) ? dateCase.toString() : "NULL";

        Sql b = new Sql();
        b.raw("INSERT INTO RS_FIELD_VALUE (ID, RESULT_ID, CATEGORY_ID, FIELD_KEY, FIELD_TYPE, "
                + "VALUE_TEXT, VALUE_NUM, VALUE_DATE, SORT_NO, CREATE_TIME, UPDATE_TIME) ");
        b.raw("SELECT SEQ_RS_FIELD_VALUE.NEXTVAL, R.ID, R.CATEGORY_ID, M.FIELD_KEY, M.FIELD_TYPE, ");
        b.raw(textCase.toString()).raw(", ").raw(valueNum).raw(", ").raw(valueDate);
        b.raw(", 1, SYSDATE, SYSDATE");
        b.raw("  FROM ( ").raw(cfg.getSourceSql()).raw(" ) ").raw(ResultSyncSqlGuard.SOURCE_ALIAS);
        b.raw("  JOIN RS_RECORD R ON R.CATEGORY_ID = ").p(cfg.getCategoryId());
        b.raw("       AND R.EXTERNAL_ID = ").raw(pkExpr);
        b.raw(" CROSS JOIN ( ").raw(mappingRows.toString()).raw(" ) M");
        b.raw(" WHERE ").raw(textCase.toString()).raw(" IS NOT NULL");
        b.raw("   AND ").raw(pkExpr).raw(" IN (").in(externalIds).raw(")");
        return b.build();
    }

    // ==================== 表达式构造 ====================

    /**
     * 按语义角色生成冗余列表达式（未配置该角色时返回 {@code NULL}）。
     */
    private String roleExpr(String role, List<ResultSyncMapping> mappings,
                            Map<String, ResultSyncColumnMeta> columns) {
        ResultSyncMapping m = findRole(role, mappings);
        if (m == null) {
            return "NULL";
        }
        String column = m.getSourceColumn();
        ResultSyncColumnMeta meta = meta(columns, column);
        String r = ref(column);

        String base;
        if (isDateType(meta)) {
            base = "YEAR".equals(role)
                    ? "TO_CHAR(" + r + ",'YYYY')"
                    : "TO_CHAR(" + r + ",'YYYY-MM-DD HH24:MI:SS')";
        } else if (isLobType(meta)) {
            // ★ SUBSTRB：目标列是 BYTE 语义（RESULT_NAME 500 字节），按字符截断会 ORA-12899
            return "SUBSTRB(" + r + ",1," + widthOf(role) + ")";
        } else {
            base = "TO_CHAR(" + r + ")";
        }
        return "SUBSTRB(" + base + ",1," + widthOf(role) + ")";
    }

    private static int widthOf(String role) {
        if ("NAME".equals(role)) {
            return W_NAME;
        }
        if ("YEAR".equals(role)) {
            return W_YEAR;
        }
        return "CODE".equals(role) ? W_CODE : W_OWNER;
    }

    /** 源行指纹：{@code RAWTOHEX(STANDARD_HASH(列1|列2|... ,'MD5'))}，每列取前 60 字符控长 */
    private String hashExpr(List<ResultSyncMapping> mappings, Map<String, ResultSyncColumnMeta> columns) {
        if (mappings == null || mappings.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        int added = 0;
        for (ResultSyncMapping m : mappings) {
            String column = m.getSourceColumn();
            if (column == null) {
                continue;
            }
            if (added > 0) {
                sb.append("||'|'||");
            }
            // SUBSTRB：按字节限长，避免多列拼接超过 VARCHAR2(4000) 上限（ORA-01489）
            sb.append("SUBSTRB(NVL(TO_CHAR(").append(ref(column)).append("),'~'),1,")
                    .append(HASH_COLUMN_CHARS).append(")");
            added++;
        }
        if (added == 0) {
            return null;
        }
        return "RAWTOHEX(STANDARD_HASH(" + sb + ",'MD5'))";
    }

    /**
     * 文本形态表达式（TEXT/TEXTAREA/RICH_TEXT/SELECT/USER/ORG 目标）。
     *
     * <p>★ 一律用 {@code SUBSTRB}：{@code RS_FIELD_VALUE.VALUE_TEXT} 是 2000 <b>字节</b>，
     * 按字符截断时中文最多可到 6000 字节 → {@code ORA-12899}。</p>
     */
    private static String textExpr(String column, ResultSyncColumnMeta meta, String targetFieldType) {
        String r = ref(column);
        if (isLobType(meta)) {
            return "SUBSTRB(" + r + ",1,2000)";
        }
        if (isDateType(meta)) {
            String fmt = "DATE".equalsIgnoreCase(targetFieldType) ? "YYYY-MM-DD" : "YYYY-MM-DD HH24:MI:SS";
            return "SUBSTRB(TO_CHAR(" + r + ",'" + fmt + "'),1,2000)";
        }
        return "SUBSTRB(TO_CHAR(" + r + "),1,2000)";
    }

    /** 数值形态表达式（非法数值落 NULL，由 VALUE_TEXT 保留原文，不整批失败） */
    private static String numExpr(String column, ResultSyncColumnMeta meta) {
        String r = ref(column);
        if (isNumericType(meta)) {
            return r;
        }
        String txt = "TO_CHAR(" + r + ")";
        return "CASE WHEN REGEXP_LIKE(" + txt + ",'^[+-]?[0-9]+([.][0-9]+)?$') THEN TO_NUMBER(" + txt + ") END";
    }

    /** 日期形态表达式（字符串源按 yyyy-MM-dd / yyyy-MM-dd HH:mm:ss 解析，非法落 NULL） */
    private static String dateExpr(String column, ResultSyncColumnMeta meta) {
        String r = ref(column);
        if (isDateType(meta)) {
            return r;
        }
        String txt = "TO_CHAR(" + r + ")";
        return "CASE WHEN NOT REGEXP_LIKE(" + txt + ",'^[0-9]{4}-[0-9]{2}-[0-9]{2}') THEN NULL"
                + " WHEN LENGTH(" + txt + ") <= 10 THEN TO_DATE(" + txt + ",'YYYY-MM-DD')"
                + " ELSE TO_DATE(" + txt + ",'YYYY-MM-DD HH24:MI:SS') END";
    }

    /** 水位列的文本形态（用于回存 LAST_WATERMARK，保证字符串单调可比） */
    private static String watermarkTextExpr(String wmRef, ResultSyncColumnMeta meta) {
        if (isDateType(meta)) {
            return "TO_CHAR(" + wmRef + ",'YYYY-MM-DD HH24:MI:SS')";
        }
        return "TO_CHAR(" + wmRef + ")";
    }

    /** 追加水位比较值（按源列类型做显式转换，避免隐式转换导致 ORA-01861 / 字符串比大小失真） */
    private static String wmValueSql(String lastWm, ResultSyncColumnMeta meta) {
        if (isDateType(meta)) {
            return "TO_DATE(?,'YYYY-MM-DD HH24:MI:SS')";
        }
        if (isNumericType(meta)) {
            return "TO_NUMBER(?)";
        }
        return "?";
    }

    // ==================== 元数据辅助 ====================

    private static ResultSyncMapping findRole(String role, List<ResultSyncMapping> mappings) {
        if (mappings == null) {
            return null;
        }
        for (ResultSyncMapping m : mappings) {
            if (m.getFieldKey() == null || m.getSourceColumn() == null) {
                continue;
            }
            if (role.equalsIgnoreCase(m.getSemanticRole())) {
                return m;
            }
        }
        return null;
    }

    private static String pkExpr(ResultSyncConfig cfg) {
        String pk = trimToNull(cfg.getPkExpr());
        if (pk == null) {
            throw new ResultShareException("同步配置缺少主键表达式，请重新保存配置");
        }
        return pk;
    }

    private static ResultSyncColumnMeta meta(Map<String, ResultSyncColumnMeta> columns, String column) {
        if (columns == null || column == null) {
            return null;
        }
        return columns.get(column.toUpperCase());
    }

    private static String ref(String column) {
        return ResultSyncSqlGuard.SOURCE_ALIAS + "." + ResultSyncSqlGuard.quoteIdentifier(column);
    }

    private static boolean isDateType(ResultSyncColumnMeta meta) {
        String t = typeOf(meta);
        return t.contains("DATE") || t.contains("TIME");
    }

    private static boolean isNumericType(ResultSyncColumnMeta meta) {
        String t = typeOf(meta);
        return t.contains("NUMBER") || t.contains("INT") || t.contains("DECIMAL")
                || t.contains("FLOAT") || t.contains("DOUBLE") || t.contains("NUMERIC");
    }

    private static boolean isLobType(ResultSyncColumnMeta meta) {
        String t = typeOf(meta);
        return t.contains("CLOB") || t.contains("BLOB") || t.contains("LONG");
    }

    private static String typeOf(ResultSyncColumnMeta meta) {
        return meta == null || meta.getJdbcType() == null
                ? "" : meta.getJdbcType().trim().toUpperCase();
    }

    /**
     * 目标字段类型 → EAV 值分组。
     *
     * @param fieldType 字段类型码
     * @return {@link #GROUP_TEXT} / {@link #GROUP_NUMBER} / {@link #GROUP_DATE}
     */
    public static String groupOf(String fieldType) {
        if (fieldType == null) {
            return GROUP_TEXT;
        }
        String t = fieldType.trim().toUpperCase();
        if ("NUMBER".equals(t)) {
            return GROUP_NUMBER;
        }
        if ("DATE".equals(t) || "DATETIME".equals(t)) {
            return GROUP_DATE;
        }
        return GROUP_TEXT;
    }

    private static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    // ==================== SQL 片段构造器 ====================

    /**
     * SQL 与参数容器。
     */
    public static final class SqlBundle {

        private final String sql;
        private final List<Object> params;

        public SqlBundle(String sql, List<Object> params) {
            this.sql = sql;
            this.params = params;
        }

        public String getSql() {
            return sql;
        }

        public List<Object> getParams() {
            return params;
        }

        public Object[] paramArray() {
            return params.toArray(new Object[0]);
        }
    }

    /**
     * 顺序拼接器：{@code raw()} 拼 SQL 片段、{@code p()} 追加一个 {@code ?} 绑定，
     * 保证参数顺序与文本顺序天然一致。
     */
    private static final class Sql {

        private final StringBuilder sb = new StringBuilder();
        private final List<Object> params = new ArrayList<Object>();

        Sql raw(String s) {
            sb.append(s);
            return this;
        }

        Sql p(Object value) {
            sb.append('?');
            params.add(value);
            return this;
        }

        /** 追加水位比较值（按源列类型显式转换后绑定） */
        Sql wmValue(String lastWm, ResultSyncColumnMeta meta) {
            sb.append(wmValueSql(lastWm, meta));
            params.add(lastWm);
            return this;
        }

        /** 追加 {@code ?,?,?...} 并逐个绑定 */
        Sql in(List<?> values) {
            for (int i = 0; i < values.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                sb.append('?');
                params.add(values.get(i));
            }
            return this;
        }

        SqlBundle build() {
            return new SqlBundle(sb.toString(), params);
        }
    }
}
