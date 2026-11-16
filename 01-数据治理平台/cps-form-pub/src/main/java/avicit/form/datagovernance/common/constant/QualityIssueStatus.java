package avicit.form.datagovernance.common.constant;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 质量问题状态机定义。
 *
 * <p>状态流转主线（对应方案 5.2 节闭环状态机）：</p>
 * <pre>
 *   OPEN（待处理）
 *     ↓ 定级
 *   TRIAGED（已定级）
 *     ↓ 派单
 *   ASSIGNED（已派单）
 *     ↓ 开工
 *   FIXING（整改中）
 *     ↓ 提交
 *   PENDING_VERIFY（待复检）
 *     ↓ 复检通过
 *   CLOSED（已关闭）
 *
 *   分支终态：IGNORED（已忽略）/ FALSE_POSITIVE（误报）/ ACCEPTED_RISK（接受风险）
 * </pre>
 *
 * <p><b>兼容性说明</b>：历史版本前端与接口使用 {@code FIXED} 表示"已修复待复检"，
 * 语义等同于 {@link #PENDING_VERIFY}。本类将 {@code FIXED} 作为 {@code PENDING_VERIFY}
 * 的<b>别名</b>参与流转校验，但<b>不改写库中已存取值</b>——避免破坏既有前端展示与
 * 已配置的筛选条件。新代码建议统一使用 {@link #PENDING_VERIFY}。</p>
 *
 * <p><b>校验策略</b>：流转表设计为"宽松"——只拦截非法状态码（拼写错误、未定义值），
 * 不强制业务顺序（例如允许 OPEN 直接跳 FIXED 以支持"直接修复"场景），
 * 避免对既有前端流程造成破坏性约束。</p>
 *
 * @author datagovernance Team
 * @since 2026-09-11
 */
public final class QualityIssueStatus {

    /** 待处理（新建问题的初始状态） */
    public static final String OPEN = "OPEN";
    /** 已定级（完成严重度/整改模式判定） */
    public static final String TRIAGED = "TRIAGED";
    /** 已派单（已指派责任部门/责任人） */
    public static final String ASSIGNED = "ASSIGNED";
    /** 整改中 */
    public static final String FIXING = "FIXING";
    /** 待复检（整改完成，等待验证） */
    public static final String PENDING_VERIFY = "PENDING_VERIFY";
    /** 已关闭（复检通过，闭环完成） */
    public static final String CLOSED = "CLOSED";
    /** 已忽略（业务确认无需处理） */
    public static final String IGNORED = "IGNORED";
    /** 误报（检查规则误判） */
    public static final String FALSE_POSITIVE = "FALSE_POSITIVE";
    /** 接受风险（确认存在但业务接受） */
    public static final String ACCEPTED_RISK = "ACCEPTED_RISK";

    /** 历史别名：语义等同于 {@link #PENDING_VERIFY}，保留以兼容既有前端与接口 */
    public static final String LEGACY_FIXED = "FIXED";

    /** 全部受支持的状态码（含历史别名） */
    private static final Set<String> SUPPORTED;

    /** 状态中文名（用于提示信息与前端展示） */
    private static final Map<String, String> LABELS;

    /** 流转表：key = 当前状态（规范名），value = 允许流转到的状态集合 */
    private static final Map<String, Set<String>> TRANSITIONS;

    static {
        Set<String> supported = new HashSet<String>(Arrays.asList(
                OPEN, TRIAGED, ASSIGNED, FIXING, PENDING_VERIFY, CLOSED,
                IGNORED, FALSE_POSITIVE, ACCEPTED_RISK, LEGACY_FIXED));
        SUPPORTED = Collections.unmodifiableSet(supported);

        Map<String, String> labels = new HashMap<String, String>();
        labels.put(OPEN, "待处理");
        labels.put(TRIAGED, "已定级");
        labels.put(ASSIGNED, "已派单");
        labels.put(FIXING, "整改中");
        labels.put(PENDING_VERIFY, "待复检");
        labels.put(LEGACY_FIXED, "已修复（待复检）");
        labels.put(CLOSED, "已关闭");
        labels.put(IGNORED, "已忽略");
        labels.put(FALSE_POSITIVE, "误报");
        labels.put(ACCEPTED_RISK, "接受风险");
        LABELS = Collections.unmodifiableMap(labels);

        // 终态分支：均可回退到 OPEN（业务重新启用该问题）
        Set<String> reopenable = new HashSet<String>(Arrays.asList(OPEN));

        Map<String, Set<String>> t = new HashMap<String, Set<String>>();
        // 待处理：可直接进入任意后续状态（含"直接修复"与"直接忽略"）
        t.put(OPEN, new HashSet<String>(Arrays.asList(
                OPEN, TRIAGED, ASSIGNED, FIXING, PENDING_VERIFY,
                IGNORED, FALSE_POSITIVE, ACCEPTED_RISK, CLOSED)));
        // 已定级：派单 / 开工 / 直接处置 / 退回
        t.put(TRIAGED, new HashSet<String>(Arrays.asList(
                OPEN, ASSIGNED, FIXING, PENDING_VERIFY,
                IGNORED, FALSE_POSITIVE, ACCEPTED_RISK, CLOSED)));
        // 已派单：开工 / 直接提交 / 处置 / 退回
        t.put(ASSIGNED, new HashSet<String>(Arrays.asList(
                OPEN, TRIAGED, FIXING, PENDING_VERIFY,
                IGNORED, FALSE_POSITIVE, ACCEPTED_RISK)));
        // 整改中：提交复检 / 处置 / 退回
        t.put(FIXING, new HashSet<String>(Arrays.asList(
                OPEN, ASSIGNED, PENDING_VERIFY,
                IGNORED, FALSE_POSITIVE, ACCEPTED_RISK)));
        // 待复检：复检通过关闭 / 复检不过退回整改 / 处置
        t.put(PENDING_VERIFY, new HashSet<String>(Arrays.asList(
                OPEN, FIXING, CLOSED, IGNORED, FALSE_POSITIVE, ACCEPTED_RISK)));
        // 已关闭：仅允许"问题重现"重新打开或改判
        t.put(CLOSED, new HashSet<String>(Arrays.asList(
                OPEN, IGNORED, FALSE_POSITIVE, ACCEPTED_RISK)));
        // 三个分支终态：仅允许恢复为 OPEN
        t.put(IGNORED, reopenable);
        t.put(FALSE_POSITIVE, reopenable);
        t.put(ACCEPTED_RISK, reopenable);
        TRANSITIONS = Collections.unmodifiableMap(t);
    }

    /** 工具类禁止实例化 */
    private QualityIssueStatus() {
    }

    /**
     * 将状态码规范化为流转表使用的标准名。
     *
     * <p>{@code FIXED} 归一为 {@code PENDING_VERIFY}；其余原样大写返回。
     * 仅用于流转校验，<b>不用于写库</b>。</p>
     *
     * @param status 原始状态码，可为 null
     * @return 规范名；入参为空时返回 {@link #OPEN}
     */
    public static String canonical(String status) {
        if (status == null || status.trim().isEmpty()) {
            return OPEN;
        }
        String s = status.trim().toUpperCase();
        return LEGACY_FIXED.equals(s) ? PENDING_VERIFY : s;
    }

    /**
     * 判断状态码是否受支持（含历史别名 FIXED）。
     *
     * @param status 待校验状态码
     * @return true 表示受支持
     */
    public static boolean isSupported(String status) {
        return status != null && SUPPORTED.contains(status.trim().toUpperCase());
    }

    /**
     * 判断状态流转是否允许（宽松校验，仅拦截非法状态码）。
     *
     * @param from 当前状态
     * @param to   目标状态
     * @return true 表示允许流转；目标状态非法时返回 false
     */
    public static boolean canTransit(String from, String to) {
        String target = canonical(to);
        if (!SUPPORTED.contains(target) && !SUPPORTED.contains(to == null ? "" : to.trim().toUpperCase())) {
            return false;
        }
        Set<String> allowed = TRANSITIONS.get(canonical(from));
        return allowed != null && allowed.contains(target);
    }

    /**
     * 获取某状态的允许后继状态（规范名集合）。
     *
     * @param from 当前状态
     * @return 允许流转到的状态集合；未知状态返回空集合
     */
    public static Set<String> nextStates(String from) {
        Set<String> allowed = TRANSITIONS.get(canonical(from));
        return allowed == null ? Collections.<String>emptySet() : new LinkedHashSet<String>(allowed);
    }

    /**
     * 获取状态中文名。
     *
     * @param status 状态码
     * @return 中文名；未定义时返回原值
     */
    public static String label(String status) {
        if (status == null) {
            return "";
        }
        String key = status.trim().toUpperCase();
        String label = LABELS.get(key);
        return label == null ? status : label;
    }

    /**
     * 获取全部受支持状态码（不可变集合，无序）。
     *
     * @return 状态码集合
     */
    public static Set<String> supportedStatuses() {
        return SUPPORTED;
    }

    /**
     * 获取按业务流转顺序排列的状态码列表（用于前端渲染状态选择器）。
     *
     * <p>顺序：OPEN → TRIAGED → ASSIGNED → FIXING → PENDING_VERIFY → CLOSED，
     * 其后为三个分支终态。历史别名 {@code FIXED} 不在此列表中，
     * 但仍是合法取值（由 {@link #isSupported(String)} 判定）。</p>
     *
     * @return 有序状态码列表
     */
    public static List<String> orderedStatuses() {
        return Collections.unmodifiableList(Arrays.asList(
                OPEN, TRIAGED, ASSIGNED, FIXING, PENDING_VERIFY, CLOSED,
                IGNORED, FALSE_POSITIVE, ACCEPTED_RISK));
    }
}
