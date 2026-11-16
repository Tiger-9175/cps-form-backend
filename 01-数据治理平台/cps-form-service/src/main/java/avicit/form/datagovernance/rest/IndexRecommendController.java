package avicit.form.datagovernance.rest;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.common.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 索引推荐 Controller（V3.1 新增，修复前端 /index-recommendations 404）
 *
 * <p>GET /api/form/index-recommendations
 * 基于 Oracle 数据字典诊断「外键关联字段缺少索引」的表列，
 * 返回字段与前端 IndexRecommendPanel 对齐：id/tablespace/tableName/columnName/reason/ddl。</p>
 *
 * <p>安全兜底：数据字典受限或查询异常时返回空列表，绝不抛 500。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-31
 */
@RestController
@RequestMapping("/api/form/index-recommendations")
@DS("lcqd")
public class IndexRecommendController {

    private static final Logger log = LoggerFactory.getLogger(IndexRecommendController.class);

    /** 系统内置 Schema，诊断时排除，避免推荐 SYS 内部表 */
    private static final String SYSTEM_OWNERS =
            "('SYS','SYSTEM','OUTLN','DBSNMP','MDSYS','ORDSYS','XDB','CTXSYS','WMSYS'," +
            "'APPQOSSYS','OJVMSYS','GGSYS','AUDSYS')";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 查询索引推荐列表（外键列缺索引）
     *
     * <p>诊断口径：存在外键约束（constraint_type='R'）的列，
     * 在 ALL_IND_COLUMNS 中找不到同名列索引 → 推荐建立 BTREE 索引。</p>
     */
    @GetMapping
    public ApiResponse<List<Map<String, Object>>> recommend() {
        String sql = "SELECT ROWNUM AS \"id\", A.* FROM ( " +
                "  SELECT " +
                "    t.tablespace_name                       AS \"tablespace\", " +
                "    c.table_name                            AS \"tableName\", " +
                "    cc.column_name                          AS \"columnName\", " +
                "    '外键关联字段缺少索引，影响JOIN性能'      AS \"reason\", " +
                "    'CREATE INDEX IDX_' || c.table_name || '_' || cc.column_name || " +
                "       ' ON ' || c.table_name || '(' || cc.column_name || ')' AS \"ddl\" " +
                "  FROM all_constraints c " +
                "  JOIN all_tables t ON t.owner = c.owner AND t.table_name = c.table_name " +
                "  JOIN all_cons_columns cc " +
                "       ON cc.constraint_name = c.constraint_name " +
                "      AND cc.owner = c.owner " +
                "      AND cc.table_name = c.table_name " +
                "  WHERE c.constraint_type = 'R' " +
                "    AND NOT EXISTS ( " +
                "      SELECT 1 FROM all_ind_columns ic " +
                "      WHERE ic.table_owner = cc.owner " +
                "        AND ic.table_name = cc.table_name " +
                "        AND ic.column_name = cc.column_name " +
                "    ) " +
                "    AND c.owner NOT IN " + SYSTEM_OWNERS + " " +
                "    AND c.table_name NOT LIKE 'BIN$%' " +
                "    AND t.tablespace_name IS NOT NULL " +
                ") A WHERE ROWNUM <= 20";

        try {
            return ApiResponse.success(jdbcTemplate.queryForList(sql));
        } catch (Exception e) {
            // 数据字典受限/H2 环境：兜底空列表，保持接口可用
            log.warn("[IndexRecommend] 索引推荐诊断查询失败，返回空列表: {}", e.getMessage());
            return ApiResponse.success(Collections.emptyList());
        }
    }
}
