package avicit.form.chatbi.common;

import java.util.regex.Pattern;

/**
 * 算子意图词库（规则兜底与前端提示共用）。
 *
 * <p>说明：大模型可以理解自然语言，但规则链路、审计与低延迟兜底仍需要稳定的“词 → 算子”映射。
 * 这里只放“意图词”，不包含指标/维度同义词；后者应放在指标字典的 SYNONYMS/DIMENSIONS 中。</p>
 */
public final class ChatBiOperatorLexicon {

    private ChatBiOperatorLexicon() {
    }

    /** 两值/多值对比、差值。 */
    public static final Pattern DIFF = Pattern.compile(
            "差值|差额|差距|相差|差多少|高还是低|低还是高|高多少|低多少|多多少|少多少|相比|对比|vs|VS");

    /** 占比、比例、份额。 */
    public static final Pattern SHARE = Pattern.compile("占比|比例|百分比|份额|贡献度|贡献占比");

    /** 排名、名次。 */
    public static final Pattern RANK = Pattern.compile("排名|名次|第几|排行");

    /** 时间对比：环比/同比/较上期/较去年。 */
    public static final Pattern TIME_COMPARE = Pattern.compile(
            "环比|同比|较上月|较上期|较去年|比上月|比上期|比去年|年初至今|累计同比");

    /** 透视/交叉表。 */
    public static final Pattern PIVOT = Pattern.compile("透视|交叉表|按.+和.+(分组|统计|汇总)");

    /** 统计量。 */
    public static final Pattern STAT = Pattern.compile("中位数|分位数|标准差|方差|去重|distinct");

    /** 派生列（列间四则运算）。 */
    public static final Pattern DERIVE = Pattern.compile(
            "差值|差额|相差|比值|倍数|除以|之比|占比|百分比");

    /** 窗口：累计/移动平均/滞后。 */
    public static final Pattern WINDOW = Pattern.compile("累计|移动平均|滚动|滞后|上一期|连续\\d+");

    /** 多表关联/合并。 */
    public static final Pattern JOIN = Pattern.compile("关联|合并|联表|拼接|跨指标|两个表");

    /** 异常。 */
    public static final Pattern ANOMALY = Pattern.compile("异常|离群|偏离|突增|突降");

    /** 返回命中的主算子（无命中返回 null），用于日志/提示/路由判断。 */
    public static String primaryOperator(String question) {
        if (question == null || question.trim().isEmpty()) {
            return null;
        }
        String q = question.trim();
        if (DIFF.matcher(q).find()) {
            return "compare";
        }
        if (SHARE.matcher(q).find()) {
            return "share";
        }
        if (RANK.matcher(q).find()) {
            return "rank";
        }
        if (TIME_COMPARE.matcher(q).find()) {
            return "time_compare";
        }
        if (PIVOT.matcher(q).find()) {
            return "pivot";
        }
        if (STAT.matcher(q).find()) {
            return "stat";
        }
        if (WINDOW.matcher(q).find()) {
            return "window";
        }
        if (JOIN.matcher(q).find()) {
            return "join";
        }
        if (ANOMALY.matcher(q).find()) {
            return "anomaly";
        }
        if (DERIVE.matcher(q).find()) {
            return "derive";
        }
        return null;
    }
}
