package avicit.form.resultshare.common;

import avicit.form.resultshare.dto.FieldFilter;
import avicit.form.resultshare.dto.ResultQueryRequest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 动态列表查询 SQL 构造器（把 EAV 筛选/排序下沉到数据库）。
 *
 * <p>改造前 {@code pageDynamic} 是"全表捞进内存再过滤排序"，3 万条数据下首屏 3~5 秒；
 * 这里改为由数据库完成过滤、排序、分页，每页只回表 {@code pageSize} 条。</p>
 *
 * <h3>安全约定</h3>
 * <ul>
 *   <li>字段键必须已通过 {@code ResultQueryFilterGuard} 白名单 + 标识符正则；</li>
 *   <li>主表排序列取自本类内置白名单，只可能是常量；</li>
 *   <li>EAV 值列只可能是 {@code VALUE_TEXT / VALUE_NUM / VALUE_DATE} 三个常量；</li>
 *   <li><b>所有值一律 {@code ?} 绑定</b>，不做任何字符串拼接。</li>
 * </ul>
 *
 * @author resultshare Team
 * @since 2026-11-04
 */
public final class ResultQuerySqlBuilder {

    /** 主表可排序列白名单：归一化后的键 → SQL 列 */
    private static final Map<String, String> MAIN_ORDER_COLUMNS = new HashMap<String, String>();

    static {
        MAIN_ORDER_COLUMNS.put("ID", "R.ID");
        MAIN_ORDER_COLUMNS.put("RESULTCODE", "R.RESULT_CODE");
        MAIN_ORDER_COLUMNS.put("RESULTNAME", "R.RESULT_NAME");
        MAIN_ORDER_COLUMNS.put("CATEGORYNAME", "R.CATEGORY_CODE");
        MAIN_ORDER_COLUMNS.put("CATEGORYCODE", "R.CATEGORY_CODE");
        MAIN_ORDER_COLUMNS.put("YEARNO", "R.YEAR_NO");
        MAIN_ORDER_COLUMNS.put("OWNERUSER", "R.OWNER_USER");
        MAIN_ORDER_COLUMNS.put("OWNERORG", "R.OWNER_ORG");
        MAIN_ORDER_COLUMNS.put("TAGSTEXT", "R.TAGS_TEXT");
        MAIN_ORDER_COLUMNS.put("STATUS", "R.STATUS");
        MAIN_ORDER_COLUMNS.put("PUBLISHTIME", "R.PUBLISH_TIME");
        MAIN_ORDER_COLUMNS.put("CREATETIME", "R.CREATE_TIME");
        MAIN_ORDER_COLUMNS.put("UPDATETIME", "R.UPDATE_TIME");
    }

    private static final Pattern NUMERIC = Pattern.compile("^[+-]?[0-9]+([.][0-9]+)?$");
    private static final Pattern DATE_ONLY = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");

    /** 查询主表列（日期统一 TO_CHAR 成字符串，避免 JDBC 类型转换差异） */
    private static final String SELECT_COLUMNS =
            "R.ID, R.CATEGORY_ID, R.CATEGORY_CODE, R.RESULT_CODE, R.RESULT_NAME, R.YEAR_NO, "
                    + "R.OWNER_USER, R.OWNER_ORG, R.TAGS_TEXT, R.SEARCH_TEXT, R.STATUS, R.DEL_FLAG, "
                    + "R.EXTERNAL_ID, R.EXTERNAL_HASH, "
                    + "TO_CHAR(R.PUBLISH_TIME,'YYYY-MM-DD HH24:MI:SS') AS PUBLISH_TIME, "
                    + "TO_CHAR(R.SYNC_TIME,'YYYY-MM-DD HH24:MI:SS') AS SYNC_TIME, "
                    + "TO_CHAR(R.CREATE_TIME,'YYYY-MM-DD HH24:MI:SS') AS CREATE_TIME, "
                    + "TO_CHAR(R.UPDATE_TIME,'YYYY-MM-DD HH24:MI:SS') AS UPDATE_TIME, "
                    + "R.CREATE_BY, R.UPDATE_BY";

    private ResultQuerySqlBuilder() {
    }

    /**
     * 构造查询片段集合（无默认排序，兼容旧调用方）。
     *
     * @param req         查询请求
     * @param categoryIds 分类子树主键；null 或空表示不限
     * @param fieldTypes  fieldKey → 字段类型（用于决定值列与是否多值）
     * @return 可直接拼装的 SQL 片段
     */
    public static Query build(ResultQueryRequest req, List<Long> categoryIds, Map<String, String> fieldTypes) {
        return build(req, categoryIds, fieldTypes, null);
    }

    /**
     * 构造查询片段集合。
     *
     * @param req          查询请求
     * @param categoryIds  分类子树主键；null 或空表示不限
     * @param fieldTypes   fieldKey → 字段类型（用于决定值列与是否多值）
     * @param defaultSorts 字段配置声明的默认排序（已按优先级排好序）；
     *                     仅在调用方未显式指定 {@code orderBy} 时生效
     * @return 可直接拼装的 SQL 片段
     */
    public static Query build(ResultQueryRequest req, List<Long> categoryIds,
                              Map<String, String> fieldTypes, List<SortSpec> defaultSorts) {
        Query q = new Query();
        q.categoryIds = categoryIds;

        StringBuilder where = new StringBuilder(" WHERE R.DEL_FLAG = '0'");
        List<Object> params = new ArrayList<Object>();

        if (Boolean.TRUE.equals(req.getPublishedOnly())) {
            where.append(" AND R.STATUS = 'PUBLISHED'");
        } else {
            String status = trimToNull(req.getStatus());
            if (status != null) {
                String st = status.toUpperCase();
                if (!"DRAFT".equals(st) && !"PUBLISHED".equals(st) && !"UNPUBLISHED".equals(st)) {
                    throw new ResultShareException("不支持的状态筛选: " + status);
                }
                where.append(" AND R.STATUS = ?");
                params.add(st);
            }
        }

        // ---- 驾驶舱钻取维度 ----

        // ★ 年度必须按「生效年份」（PUBLISH_TIME，空则 CREATE_TIME）过滤，
        //   与驾驶舱「年度分布」「本年新增」同一口径。
        //   不能用 R.YEAR_NO：那是人工填写的字符串，与图表口径不一致，钻取会查到 0 条。
        String yearNo = trimToNull(req.getYearNo());
        if (yearNo != null) {
            where.append(" AND TO_CHAR(NVL(R.PUBLISH_TIME, R.CREATE_TIME),'YYYY') = ?");
            params.add(yearNo);
        }
        String ownerOrg = trimToNull(req.getOwnerOrg());
        if (ownerOrg != null) {
            where.append(" AND R.OWNER_ORG = ?");
            params.add(ownerOrg);
        }
        String ownerUser = trimToNull(req.getOwnerUser());
        if (ownerUser != null) {
            where.append(" AND R.OWNER_USER = ?");
            params.add(ownerUser);
        }
        if (Boolean.TRUE.equals(req.getIncompleteOnly())) {
            // 与 KPI「待完善」同一口径：5 个关键冗余列任一为空
            where.append(" AND (R.RESULT_CODE IS NULL OR R.RESULT_NAME IS NULL")
                    .append(" OR R.YEAR_NO IS NULL OR R.OWNER_USER IS NULL OR R.OWNER_ORG IS NULL)");
        }

        if (categoryIds != null && !categoryIds.isEmpty()) {
            where.append(" AND R.CATEGORY_ID IN (");
            for (int i = 0; i < categoryIds.size(); i++) {
                where.append(i == 0 ? "?" : ",?");
                params.add(categoryIds.get(i));
            }
            where.append(")");
        }

        String keyword = req.getKeyword() == null ? null : req.getKeyword().trim().toLowerCase();
        if (keyword != null && !keyword.isEmpty()) {
            String like = "%" + keyword + "%";
            where.append(" AND ( LOWER(R.SEARCH_TEXT) LIKE ? OR LOWER(R.RESULT_CODE) LIKE ?")
                    .append(" OR LOWER(R.RESULT_NAME) LIKE ? OR LOWER(R.OWNER_USER) LIKE ?")
                    .append(" OR LOWER(R.OWNER_ORG) LIKE ? OR LOWER(R.TAGS_TEXT) LIKE ? )");
            for (int i = 0; i < 6; i++) {
                params.add(like);
            }
        }

        if (req.getFilters() != null) {
            for (FieldFilter f : req.getFilters()) {
                if (f == null || f.getFieldKey() == null || !f.hasValues()) {
                    continue;
                }
                where.append(buildFilter(f, fieldTypes, params));
            }
        }

        q.whereSql = where.toString();
        q.whereParams = params;

        // ---- 排序 ----
        String dir = "ASC".equalsIgnoreCase(req.getOrderDir()) ? "ASC" : "DESC";
        String nulls = "ASC".equals(dir) ? "NULLS LAST" : "NULLS FIRST";
        String orderBy = req.getOrderBy() == null ? "" : req.getOrderBy().trim();

        if (isFieldKey(orderBy)) {
            String column = valueColumnOf(fieldTypes.get(orderBy));
            q.orderJoinSql = " LEFT JOIN RS_FIELD_VALUE SV ON SV.RESULT_ID = R.ID AND SV.FIELD_KEY = ?";
            q.orderJoinParams.add(orderBy);
            q.orderSql = " ORDER BY SV." + column + " " + dir + " " + nulls + ", R.ID DESC";
        } else {
            String col = MAIN_ORDER_COLUMNS.get(normalizeKey(orderBy));
            if (col != null) {
                q.orderSql = " ORDER BY " + col + " " + dir + " " + nulls + ", R.ID DESC";
            } else if (!appendDefaultSort(q, defaultSorts)) {
                // 兜底：未配置默认排序时保持原有「发布时间倒序」
                q.orderSql = " ORDER BY R.PUBLISH_TIME DESC NULLS FIRST, R.ID DESC";
            }
        }
        return q;
    }

    /**
     * 追加「字段配置」声明的默认排序（仅当调用方未显式指定 orderBy 时）。
     *
     * <p>优先级由调用方排好序后传入：DATE/DATETIME 在前、SELECT 在后，同组按字段排序号。
     * 日期类按 {@code VALUE_DATE}；下拉单选优先按选项配置顺序
     * （STATIC → {@code RS_FIELD_OPTION.SORT_NO}，DICT → {@code RS_DICT_ITEM.SORT_NO}），
     * 无选项来源时回落到选项值文本。空值统一 NULLS LAST，避免未填写的记录占满首屏。</p>
     *
     * @param q     查询片段
     * @param specs 默认排序配置（可为 null）
     * @return 是否已生成排序片段
     */
    private static boolean appendDefaultSort(Query q, List<SortSpec> specs) {
        if (specs == null || specs.isEmpty()) {
            return false;
        }
        StringBuilder joins = new StringBuilder();
        StringBuilder order = new StringBuilder();
        int idx = 0;
        for (SortSpec s : specs) {
            if (s == null || s.getFieldKey() == null) {
                continue;
            }
            String type = s.getFieldType() == null ? "" : s.getFieldType().toUpperCase();
            if (!"DATE".equals(type) && !"DATETIME".equals(type) && !"SELECT".equals(type)) {
                continue;
            }
            String dir = "ASC".equalsIgnoreCase(s.getDir()) ? "ASC" : "DESC";

            String sv = "SV" + idx;
            joins.append(" LEFT JOIN RS_FIELD_VALUE ").append(sv)
                    .append(" ON ").append(sv).append(".RESULT_ID = R.ID AND ")
                    .append(sv).append(".FIELD_KEY = ?");
            q.orderJoinParams.add(s.getFieldKey());

            String expr;
            if ("SELECT".equals(type)) {
                expr = selectOrderExpr(joins, q.orderJoinParams, s, sv, idx);
            } else {
                expr = sv + ".VALUE_DATE";
            }
            if (order.length() > 0) {
                order.append(", ");
            }
            order.append(expr).append(' ').append(dir).append(" NULLS LAST");
            idx++;
        }
        if (order.length() == 0) {
            return false;
        }
        order.append(", R.ID DESC");
        q.orderJoinSql = joins.toString();
        q.orderSql = " ORDER BY " + order;
        return true;
    }

    /**
     * 下拉单选的排序表达式：按选项配置顺序（SORT_NO），取不到时回落选项值文本。
     */
    private static String selectOrderExpr(StringBuilder joins, List<Object> joinParams,
                                          SortSpec s, String sv, int idx) {
        if ("STATIC".equalsIgnoreCase(s.getOptionsSource()) && s.getFieldId() != null) {
            String opt = "OPT" + idx;
            joins.append(" LEFT JOIN RS_FIELD_OPTION ").append(opt)
                    .append(" ON ").append(opt).append(".FIELD_ID = ? AND ")
                    .append(opt).append(".OPTION_VALUE = ").append(sv).append(".VALUE_TEXT");
            joinParams.add(s.getFieldId());
            return opt + ".SORT_NO";
        }
        if ("DICT".equalsIgnoreCase(s.getOptionsSource()) && s.getDictCode() != null) {
            String di = "DI" + idx;
            joins.append(" LEFT JOIN RS_DICT_ITEM ").append(di)
                    .append(" ON ").append(di).append(".DICT_CODE = ? AND ")
                    .append(di).append(".ITEM_VALUE = ").append(sv).append(".VALUE_TEXT");
            joinParams.add(s.getDictCode());
            return di + ".SORT_NO";
        }
        return sv + ".VALUE_TEXT";
    }

    /**
     * 构造单个字段筛选的 EXISTS 子查询。
     *
     * <p>参数入列顺序必须与 SQL 中 {@code ?} 出现顺序一致：
     * 先绑 {@code FIELD_KEY}，再绑各比较值。</p>
     */
    private static String buildFilter(FieldFilter f, Map<String, String> fieldTypes, List<Object> params) {
        String type = fieldTypes == null ? null : fieldTypes.get(f.getFieldKey());
        String column = valueColumnOf(type);
        boolean multi = isMultiValueType(type);
        String op = f.getOp() == null ? FieldFilter.OP_EQ : f.getOp().toUpperCase();

        // 多值字段（库内存逗号拼接串）：EQ / IN 用"前后补逗号"做精确命中
        if (multi && (FieldFilter.OP_EQ.equals(op) || FieldFilter.OP_IN.equals(op))) {
            List<String> vals = nonEmpty(f.getValues());
            if (vals.isEmpty()) {
                return "";
            }
            StringBuilder sb = new StringBuilder();
            sb.append(" AND EXISTS (SELECT 1 FROM RS_FIELD_VALUE V WHERE V.RESULT_ID = R.ID")
                    .append(" AND V.FIELD_KEY = ? AND (");
            params.add(f.getFieldKey());
            for (int i = 0; i < vals.size(); i++) {
                if (i > 0) {
                    sb.append(" OR ");
                }
                sb.append("( ',' || V.VALUE_TEXT || ',' ) LIKE ?");
                params.add("%," + vals.get(i) + ",%");
            }
            sb.append("))");
            return sb.toString();
        }

        StringBuilder cond = new StringBuilder();
        String valueExpr = typedParam(column, type);
        List<Object> condParams = new ArrayList<Object>();

        if (FieldFilter.OP_IN.equals(op)) {
            List<String> vals = nonEmpty(f.getValues());
            if (vals.isEmpty()) {
                return "";
            }
            cond.append(column).append(" IN (");
            for (int i = 0; i < vals.size(); i++) {
                cond.append(i == 0 ? "" : ",").append(valueExpr);
                condParams.add(normalizeValue(vals.get(i), type));
            }
            cond.append(")");
        } else if (FieldFilter.OP_BETWEEN.equals(op)) {
            String low = f.getFirstValue();
            String high = f.getSecondValue();
            if (low == null || high == null) {
                return "";
            }
            cond.append(column).append(" BETWEEN ").append(valueExpr).append(" AND ").append(valueExpr);
            condParams.add(normalizeValue(low, type));
            condParams.add(normalizeValue(high, type));
        } else if (FieldFilter.OP_LIKE.equals(op)) {
            cond.append(column).append(" LIKE ?");
            condParams.add("%" + (f.getFirstValue() == null ? "" : f.getFirstValue()) + "%");
        } else {
            String operator = FieldFilter.OP_GT.equals(op) ? ">" : (FieldFilter.OP_LT.equals(op) ? "<" : "=");
            cond.append(column).append(" ").append(operator).append(" ").append(valueExpr);
            condParams.add(normalizeValue(f.getFirstValue(), type));
        }

        // ★ 参数顺序：FIELD_KEY 先，比较值后（与 SQL 片段出现顺序一致）
        params.add(f.getFieldKey());
        params.addAll(condParams);

        return " AND EXISTS (SELECT 1 FROM RS_FIELD_VALUE V WHERE V.RESULT_ID = R.ID"
                + " AND V.FIELD_KEY = ? AND " + cond + ")";
    }

    /** 值转换表达式：数值/日期做显式转换，文本直接绑定 */
    private static String typedParam(String column, String fieldType) {
        if ("VALUE_NUM".equals(column)) {
            return "TO_NUMBER(?)";
        }
        if ("VALUE_DATE".equals(column)) {
            return "TO_DATE(?, 'YYYY-MM-DD HH24:MI:SS')";
        }
        return "?";
    }

    /** 数值/日期做格式校验与补全，避免 ORA-01722 / ORA-01861 整句失败 */
    private static String normalizeValue(String v, String fieldType) {
        if (v == null) {
            return null;
        }
        String t = v.trim();
        if ("NUMBER".equalsIgnoreCase(fieldType)) {
            if (!NUMERIC.matcher(t).matches()) {
                throw new ResultShareException("筛选值不是合法数字: " + v);
            }
            return t;
        }
        if ("DATE".equalsIgnoreCase(fieldType) || "DATETIME".equalsIgnoreCase(fieldType)) {
            if (DATE_ONLY.matcher(t).matches()) {
                return t + " 00:00:00";
            }
            return t;
        }
        return t;
    }

    /** 字段类型 → 值表列 */
    public static String valueColumnOf(String fieldType) {
        if (fieldType == null) {
            return "VALUE_TEXT";
        }
        String t = fieldType.toUpperCase();
        if ("NUMBER".equals(t)) {
            return "VALUE_NUM";
        }
        if ("DATE".equals(t) || "DATETIME".equals(t)) {
            return "VALUE_DATE";
        }
        return "VALUE_TEXT";
    }

    private static boolean isMultiValueType(String fieldType) {
        if (fieldType == null) {
            return false;
        }
        String t = fieldType.toUpperCase();
        return "MULTI_SELECT".equals(t) || "TAGS".equals(t);
    }

    private static boolean isFieldKey(String s) {
        return s != null && s.startsWith("field_");
    }

    private static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static String normalizeKey(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = Character.toUpperCase(s.charAt(i));
            if (Character.isLetterOrDigit(c)) {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static List<String> nonEmpty(List<String> values) {
        List<String> out = new ArrayList<String>();
        if (values != null) {
            for (String v : values) {
                if (v != null && !v.trim().isEmpty()) {
                    out.add(v.trim());
                }
            }
        }
        return out;
    }

    /**
     * 默认排序项（由字段配置派生）。
     *
     * <p>{@code fieldId / optionsSource / dictCode} 仅在 SELECT 需要按选项顺序排序时使用。</p>
     */
    public static class SortSpec {

        private String fieldKey;
        private String fieldType;
        /** ASC / DESC */
        private String dir;
        private Long fieldId;
        /** NONE / STATIC / DICT */
        private String optionsSource;
        private String dictCode;

        public String getFieldKey() {
            return fieldKey;
        }

        public void setFieldKey(String fieldKey) {
            this.fieldKey = fieldKey;
        }

        public String getFieldType() {
            return fieldType;
        }

        public void setFieldType(String fieldType) {
            this.fieldType = fieldType;
        }

        public String getDir() {
            return dir;
        }

        public void setDir(String dir) {
            this.dir = dir;
        }

        public Long getFieldId() {
            return fieldId;
        }

        public void setFieldId(Long fieldId) {
            this.fieldId = fieldId;
        }

        public String getOptionsSource() {
            return optionsSource;
        }

        public void setOptionsSource(String optionsSource) {
            this.optionsSource = optionsSource;
        }

        public String getDictCode() {
            return dictCode;
        }

        public void setDictCode(String dictCode) {
            this.dictCode = dictCode;
        }
    }

    /** 构造结果 */
    public static class Query {

        private List<Long> categoryIds;
        private String whereSql;
        private List<Object> whereParams = new ArrayList<Object>();
        private String orderJoinSql;
        private List<Object> orderJoinParams = new ArrayList<Object>();
        private String orderSql;

        /** 计数 SQL（无需 JOIN 与排序） */
        public String countSql() {
            return "SELECT COUNT(*) FROM RS_RECORD R" + whereSql;
        }

        /** 分页 SQL（ROWNUM 双层，Oracle 12.1 兼容） */
        public String pageSql() {
            StringBuilder sb = new StringBuilder();
            sb.append("SELECT * FROM ( SELECT A.*, ROWNUM RN FROM ( SELECT ").append(SELECT_COLUMNS)
                    .append(" FROM RS_RECORD R");
            if (orderJoinSql != null) {
                sb.append(orderJoinSql);
            }
            sb.append(whereSql).append(orderSql)
                    .append(" ) A WHERE ROWNUM <= ? ) WHERE RN > ?");
            return sb.toString();
        }

        /** 分页参数：JOIN 参数 → WHERE 参数 → endRow → startRow */
        public Object[] pageArgs(long startRow, long endRow) {
            List<Object> all = new ArrayList<Object>();
            all.addAll(orderJoinParams);
            all.addAll(whereParams);
            all.add(Long.valueOf(endRow));
            all.add(Long.valueOf(startRow));
            return all.toArray();
        }

        public Object[] countArgs() {
            return whereParams.toArray();
        }

        public List<Long> getCategoryIds() {
            return categoryIds;
        }
    }
}
