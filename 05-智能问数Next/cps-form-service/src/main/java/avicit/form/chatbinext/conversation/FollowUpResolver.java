package avicit.form.chatbinext.conversation;

import org.springframework.stereotype.Component;

import java.util.Locale;

/** 将常见追问改写成独立问题；只做确定性承接，不猜测复杂语义。 */
@Component("chatBiNextFollowUpResolver")
public class FollowUpResolver {

    public Resolution resolve(String question, ConversationState context) {
        String q = question == null ? "" : question.trim();
        if (q.isEmpty() || context == null || isBlank(context.getLastQuestion())) {
            return new Resolution(q, false);
        }
        String lower = q.toLowerCase(Locale.ROOT);
        boolean follow = startsWithAny(lower, "按", "各", "再看", "换成", "换为")
                || lower.contains("呢") || lower.contains("只看")
                || lower.contains("其中") || lower.contains("筛选");
        if (!follow) {
            return new Resolution(q, false);
        }
        String dimension = dimension(lower);
        if (dimension != null && !isBlank(context.getDatasetName())) {
            // “按分类呢” -> “按分类统计<上一数据集>数量”
            return new Resolution("按" + dimension + "统计" + context.getDatasetName() + "数量", true);
        }
        if (lower.contains("只看") || lower.contains("其中") || lower.contains("筛选")) {
            return new Resolution(context.getLastQuestion() + " " + q, true);
        }
        if (lower.contains("呢")) {
            return new Resolution(context.getLastQuestion(), true);
        }
        return new Resolution(q, false);
    }

    private String dimension(String q) {
        if (q.contains("业务域") || q.contains("数据域")) {
            return "业务域";
        }
        if (q.contains("分类")) {
            return "分类";
        }
        if (q.contains("状态")) {
            return "状态";
        }
        if (q.contains("负责人") || q.contains("责任人")) {
            return "负责人";
        }
        if (q.contains("组织") || q.contains("部门")) {
            return "组织";
        }
        if (q.contains("统计视角") || q.contains("视角")) {
            return "统计视角";
        }
        if (q.contains("维度")) {
            return "维度";
        }
        return null;
    }

    private static boolean startsWithAny(String value, String... prefixes) {
        for (String prefix : prefixes) {
            if (value.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public static final class Resolution {
        private final String question;
        private final boolean inherited;

        public Resolution(String question, boolean inherited) {
            this.question = question;
            this.inherited = inherited;
        }

        public String getQuestion() { return question; }
        public boolean isInherited() { return inherited; }
    }
}
