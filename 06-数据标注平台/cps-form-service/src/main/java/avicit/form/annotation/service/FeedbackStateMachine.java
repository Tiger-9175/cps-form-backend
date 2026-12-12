package avicit.form.annotation.service;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** 反馈状态机：OPEN → TRIAGED → FIXED → CLOSED。 */
public final class FeedbackStateMachine {

    private static final Map<String, Set<String>> ALLOWED = new HashMap<String, Set<String>>();

    static {
        ALLOWED.put("OPEN", new HashSet<String>(Arrays.asList("TRIAGED", "CLOSED")));
        ALLOWED.put("TRIAGED", new HashSet<String>(Arrays.asList("FIXED", "CLOSED")));
        ALLOWED.put("FIXED", new HashSet<String>(Arrays.asList("CLOSED")));
    }

    private FeedbackStateMachine() {
    }

    public static boolean canTransition(String from, String to) {
        if (from == null || to == null) {
            return false;
        }
        Set<String> targets = ALLOWED.get(from.trim().toUpperCase());
        return targets != null && targets.contains(to.trim().toUpperCase());
    }
}
