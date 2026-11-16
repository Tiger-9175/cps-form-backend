package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.QualitySpcResultMapper;
import avicit.form.datagovernance.entity.QualityRule;
import avicit.form.datagovernance.entity.QualitySpcResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * SPC 控制图计算服务（P1 建设）
 *
 * <p>recalculate 以 DG_QUALITY_ISSUE 为数据源，按天聚合指定规则的日新增问题数，
 * 构成 c 图（缺陷计数控制图）序列，计算中心线(CL)、上下控制限(UCL/LCL)、
 * 西格玛水平并执行判异（超限 / 连续7点同侧），幂等写入 DG_QUALITY_SPC_RESULT。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-31
 */
@Service
@DS("lcqd")
public class QualitySpcResultServiceImpl extends BaseServiceImpl<QualitySpcResultMapper, QualitySpcResult>
        implements IQualitySpcResultService {

    private static final Logger log = LoggerFactory.getLogger(QualitySpcResultServiceImpl.class);

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /** 判异：连续同侧点数阈值 */
    private static final int RUN_RULE_N = 7;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private IQualityRuleService qualityRuleService;

    @Override
    public List<QualitySpcResult> recalculate(Long ruleId, int days) {
        if (ruleId == null) {
            throw new IllegalArgumentException("ruleId 不能为空");
        }
        if (days < 7) days = 30;
        if (days > 365) days = 365;

        // 1. 校验规则存在并取得规则名（关联 DG_QUALITY_ISSUE.RULE_NAME）
        QualityRule rule = findRuleById(ruleId);
        if (rule == null) {
            throw new IllegalArgumentException("规则不存在: ruleId=" + ruleId);
        }

        // 2. 按天聚合日新增问题数
        Map<String, Long> daily = aggregateDaily(rule.getRuleName(), days);

        // 3. 计算控制限（c 图：CL=均值, UCL/LCL=CL±3σ）
        double[] series = toSeries(daily, days);
        double cl = mean(series);
        double sigma = stddev(series, cl);
        double ucl = round2(cl + 3 * sigma);
        double lcl = round2(Math.max(0.0, cl - 3 * sigma));
        double sigmaLevel = sigma > 1e-9 ? 3.0 : 0.0;

        // 4. 幂等：删除该规则近 days 天旧记录
        jdbcTemplate.update(
                "DELETE FROM DG_QUALITY_SPC_RESULT WHERE RULE_ID = ? AND CHECK_DATE >= TRUNC(SYSDATE) - ?",
                ruleId, days - 1);

        // 5. 生成 SPC 点（含判异）
        List<QualitySpcResult> points = buildPoints(rule, daily, days, cl, ucl, lcl, sigmaLevel);
        for (QualitySpcResult p : points) {
            p.setCreateTime(LocalDateTime.now().format(DTF));
            save(p);
        }
        log.info("SPC 重算完成: ruleId={}, ruleName={}, days={}, points={}",
                ruleId, rule.getRuleName(), days, points.size());
        return points;
    }

    @Override
    public List<QualitySpcResult> listByRule(Long ruleId, int days) {
        if (ruleId == null) {
            throw new IllegalArgumentException("ruleId 不能为空");
        }
        if (days < 7) days = 30;
        if (days > 365) days = 365;
        return jdbcTemplate.query(
                "SELECT ID, RULE_ID AS ruleId, COALESCE(TABLE_NAME,'') AS tableName, "
                        + "TO_CHAR(CHECK_DATE,'YYYY-MM-DD') AS checkDate, CHECK_COUNT AS checkCount, "
                        + "FAIL_COUNT AS failCount, FAIL_RATE AS failRate, UCL AS ucl, LCL AS lcl, "
                        + "CL AS cl, SIGMA_LEVEL AS sigmaLevel, "
                        + "COALESCE(IS_OUT_OF_CONTROL,'') AS isOutOfControl, "
                        + "COALESCE(OUT_OF_CONTROL_RULE,'') AS outOfControlRule, "
                        + "COALESCE(TO_CHAR(CREATE_TIME,'YYYY-MM-DD HH24:MI:SS'),'') AS createTime "
                        + "FROM DG_QUALITY_SPC_RESULT WHERE RULE_ID = ? "
                        + "AND CHECK_DATE >= TRUNC(SYSDATE) - ? ORDER BY CHECK_DATE ASC",
                (rs, i) -> {
                    QualitySpcResult r = new QualitySpcResult();
                    r.setId(rs.getLong("ID"));
                    // 注意: SQL 别名 RULE_ID AS ruleId 被 Oracle 规范化为 RULEID（无下划线），
                    // 此处必须用 ruleId 匹配，否则 ojdbc 抛 ORA-17006 列名无效
                    r.setRuleId(rs.getLong("ruleId"));
                    r.setTableName(rs.getString("tableName"));
                    r.setCheckDate(rs.getString("checkDate"));
                    r.setCheckCount(toLong(rs.getObject("checkCount")));
                    r.setFailCount(toLong(rs.getObject("failCount")));
                    r.setFailRate(toDouble(rs.getObject("failRate")));
                    r.setUcl(toDouble(rs.getObject("ucl")));
                    r.setLcl(toDouble(rs.getObject("lcl")));
                    r.setCl(toDouble(rs.getObject("cl")));
                    r.setSigmaLevel(toDouble(rs.getObject("sigmaLevel")));
                    r.setIsOutOfControl(rs.getString("isOutOfControl"));
                    r.setOutOfControlRule(rs.getString("outOfControlRule"));
                    r.setCreateTime(rs.getString("createTime"));
                    return r;
                }, ruleId, days - 1);
    }

    // ==================== 内部实现 ====================

    private QualityRule findRuleById(Long ruleId) {
        List<QualityRule> rules = qualityRuleService.findAllRules();
        if (rules != null) {
            for (QualityRule r : rules) {
                if (r.getId() != null && r.getId().equals(ruleId)) {
                    return r;
                }
            }
        }
        return null;
    }

    /** 按天聚合某规则的日新增问题数（仅取近 days 天） */
    private Map<String, Long> aggregateDaily(String ruleName, int days) {
        Map<String, Long> map = new LinkedHashMap<>();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT TO_CHAR(FOUND_TIME, 'YYYY-MM-DD') AS D, COUNT(1) AS CNT "
                        + "FROM DG_QUALITY_ISSUE WHERE RULE_NAME = ? "
                        + "AND FOUND_TIME >= TRUNC(SYSDATE) - ? "
                        + "GROUP BY TO_CHAR(FOUND_TIME, 'YYYY-MM-DD')",
                ruleName, days - 1);
        for (Map<String, Object> row : rows) {
            map.put(String.valueOf(row.get("D")), toLong(row.get("CNT")));
        }
        return map;
    }

    /** 生成连续日期序列对应的计数值数组（缺失日期补 0） */
    private double[] toSeries(Map<String, Long> daily, int days) {
        double[] series = new double[days];
        LocalDate today = LocalDate.now();
        for (int i = 0; i < days; i++) {
            String d = today.minusDays(days - 1L - i).format(DAY_FMT);
            series[i] = daily.getOrDefault(d, 0L).doubleValue();
        }
        return series;
    }

    /** 组装 SPC 点（每点附带判异结果） */
    private List<QualitySpcResult> buildPoints(QualityRule rule, Map<String, Long> daily, int days,
                                               double cl, double ucl, double lcl, double sigmaLevel) {
        List<QualitySpcResult> points = new ArrayList<>();
        LocalDate today = LocalDate.now();
        int aboveRun = 0, belowRun = 0;
        for (int i = 0; i < days; i++) {
            String d = today.minusDays(days - 1L - i).format(DAY_FMT);
            long cnt = daily.getOrDefault(d, 0L);

            QualitySpcResult p = new QualitySpcResult();
            p.setRuleId(rule.getId());
            p.setTableName(rule.getTableFilter() != null && !rule.getTableFilter().isEmpty()
                    ? rule.getTableFilter() : "*");
            p.setCheckDate(d);
            p.setCheckCount(cnt);
            p.setFailCount(cnt);
            p.setFailRate((double) cnt);
            p.setCl(cl);
            p.setUcl(ucl);
            p.setLcl(lcl);
            p.setSigmaLevel(sigmaLevel);

            // 判异规则
            String oocRule = null;
            if (ucl > lcl && (cnt > ucl || cnt < lcl)) {
                oocRule = "超出3σ控制限";
            }
            if (cnt > cl) {
                aboveRun++;
                belowRun = 0;
            } else if (cnt < cl) {
                belowRun++;
                aboveRun = 0;
            } else {
                aboveRun = 0;
                belowRun = 0;
            }
            if (oocRule == null && (aboveRun >= RUN_RULE_N || belowRun >= RUN_RULE_N)) {
                oocRule = "连续" + RUN_RULE_N + "点同侧";
            }
            p.setIsOutOfControl(oocRule != null ? "Y" : "N");
            p.setOutOfControlRule(oocRule != null ? oocRule : "");
            points.add(p);
        }
        return points;
    }

    private double mean(double[] a) {
        if (a.length == 0) return 0.0;
        double s = 0;
        for (double v : a) s += v;
        return s / a.length;
    }

    /** 样本标准差（n>=2；n<2 返回 0） */
    private double stddev(double[] a, double mean) {
        if (a.length < 2) return 0.0;
        double s = 0;
        for (double v : a) s += (v - mean) * (v - mean);
        return Math.sqrt(s / (a.length - 1));
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private long toLong(Object o) {
        if (o == null) return 0L;
        if (o instanceof Number) return ((Number) o).longValue();
        try {
            return Long.parseLong(String.valueOf(o).trim());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    private double toDouble(Object o) {
        if (o == null) return 0.0;
        if (o instanceof Number) return ((Number) o).doubleValue();
        try {
            return Double.parseDouble(String.valueOf(o).trim());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }
}
