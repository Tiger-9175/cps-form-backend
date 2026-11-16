package avicit.form.chatbi.service;

import avicit.form.chatbi.dao.ChatBiOpsAlertDao;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 运营告警确认/静默；静默到期后自动恢复。 */
@Service
public class ChatBiOpsAlertService {

    private final ChatBiOpsAlertDao dao;

    public ChatBiOpsAlertService(ChatBiOpsAlertDao dao) {
        this.dao = dao;
    }

    public List<Map<String, Object>> visible(List<Map<String, Object>> alerts) {
        if (alerts == null || alerts.isEmpty()) {
            return Collections.emptyList();
        }
        Map<String, Map<String, Object>> states = new LinkedHashMap<>();
        for (Map<String, Object> row : dao.findAll()) {
            states.put(String.valueOf(row.get("alertCode")), row);
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> alert : alerts) {
            String code = String.valueOf(alert.get("code"));
            Map<String, Object> state = states.get(code);
            if (state != null) {
                String status = String.valueOf(state.get("status"));
                if ("ACK".equalsIgnoreCase(status)) {
                    continue;
                }
                if ("SILENCED".equalsIgnoreCase(status)
                        && "Y".equalsIgnoreCase(String.valueOf(state.get("silenced")))) {
                    continue;
                }
            }
            out.add(alert);
        }
        return out;
    }

    public void ack(String code, String user) {
        if (code == null || code.trim().isEmpty()) {
            throw new IllegalArgumentException("告警编码不能为空");
        }
        dao.ack(code.trim(), user);
    }

    public void silence(String code, int minutes, String user) {
        if (code == null || code.trim().isEmpty()) {
            throw new IllegalArgumentException("告警编码不能为空");
        }
        int m = Math.min(Math.max(minutes, 1), 7 * 24 * 60);
        dao.silence(code.trim(), m, user);
    }
}
