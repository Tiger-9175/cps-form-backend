package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.dao.ChatBiBoardDao;
import avicit.form.chatbi.dao.ChatBiBoardItemDao;
import avicit.form.chatbi.dao.ChatBiBoardShareDao;
import avicit.form.chatbi.entity.ChatBiBoard;
import avicit.form.chatbi.entity.ChatBiBoardItem;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 看板只读分享：快照保存看板标题和图表项，不暴露 owner。 */
@Service
public class ChatBiBoardShareService {

    private final ChatBiBoardShareDao shareDao;
    private final ChatBiBoardDao boardDao;
    private final ChatBiBoardItemDao itemDao;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ChatBiBoardShareService(ChatBiBoardShareDao shareDao,
                                   ChatBiBoardDao boardDao,
                                   ChatBiBoardItemDao itemDao) {
        this.shareDao = shareDao;
        this.boardDao = boardDao;
        this.itemDao = itemDao;
    }

    public String create(ChatBiUser user, Long boardId) {
        ChatBiBoard board = boardDao.findByIdAndOwner(boardId, user.getUserId());
        if (board == null) {
            throw new IllegalArgumentException("看板不存在或无权分享");
        }
        List<ChatBiBoardItem> items = itemDao.findByBoardId(boardId);
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("title", board.getTitle());
        List<Map<String, Object>> rows = new ArrayList<>();
        for (ChatBiBoardItem item : items) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("question", item.getQuestion());
            row.put("chartType", item.getChartType());
            row.put("payloadJson", item.getPayloadJson());
            rows.add(row);
        }
        snapshot.put("items", rows);
        String token = UUID.randomUUID().toString().replace("-", "");
        try {
            shareDao.insert(token, boardId, board.getTitle(),
                    objectMapper.writeValueAsString(snapshot), user.getUserId());
        } catch (Exception e) {
            throw new IllegalStateException("看板快照生成失败", e);
        }
        return token;
    }

    public Map<String, Object> snapshot(String token) {
        if (token == null || token.trim().isEmpty()) {
            throw new IllegalArgumentException("分享令牌不能为空");
        }
        Map<String, Object> row = shareDao.findActive(token.trim());
        if (row == null) {
            throw new IllegalArgumentException("分享已过期或不存在");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("title", row.get("title"));
        data.put("createTime", row.get("createTime"));
        data.put("viewCount", row.get("viewCount"));
        String raw = textOf(row.get("snapshotJson"));
        try {
            data.put("snapshot", objectMapper.readTree(raw));
        } catch (Exception e) {
            data.put("snapshotRaw", raw);
        }
        shareDao.incrementView(token.trim());
        return data;
    }

    private static String textOf(Object raw) {
        try {
            if (raw instanceof java.sql.Clob) {
                java.sql.Clob clob = (java.sql.Clob) raw;
                return clob.getSubString(1, (int) clob.length());
            }
        } catch (Exception ignored) {
            // fallback
        }
        return raw == null ? "" : String.valueOf(raw);
    }
}
