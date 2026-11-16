package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.dao.ChatBiBoardDao;
import avicit.form.chatbi.dao.ChatBiBoardItemDao;
import avicit.form.chatbi.entity.ChatBiBoard;
import avicit.form.chatbi.entity.ChatBiBoardItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 看板服务：全部读写按 OWNER_USER_ID 隔离。
 * boardId 未指定时自动落入当前用户的「我的看板」（不存在则创建）。
 */
@Service
public class ChatBiBoardService {

    private static final Logger log = LoggerFactory.getLogger(ChatBiBoardService.class);
    private static final String DEFAULT_BOARD = "我的看板";
    private static final Set<String> CHART_TYPES = new HashSet<>(
            Arrays.asList("bar", "line", "pie", "number", "table"));

    private final ChatBiBoardDao boardDao;
    private final ChatBiBoardItemDao itemDao;

    public ChatBiBoardService(ChatBiBoardDao boardDao, ChatBiBoardItemDao itemDao) {
        this.boardDao = boardDao;
        this.itemDao = itemDao;
    }

    public List<ChatBiBoard> list(String userId) {
        return boardDao.findByOwner(userId);
    }

    public List<ChatBiBoardItem> items(String userId, Long boardId) {
        requireBoard(userId, boardId);
        return itemDao.findByBoardId(boardId);
    }

    public ChatBiBoardItem addItem(ChatBiUser user, Long boardId, ChatBiBoardItem item) {
        if (item == null) {
            throw new IllegalArgumentException("收藏内容不能为空");
        }
        if (isBlank(item.getQuestion())) {
            throw new IllegalArgumentException("问题不能为空");
        }
        if (isBlank(item.getChartType()) || !CHART_TYPES.contains(item.getChartType())) {
            throw new IllegalArgumentException("不支持的图表类型: " + item.getChartType());
        }
        if (isBlank(item.getPayloadJson())) {
            throw new IllegalArgumentException("数据快照不能为空");
        }
        if (item.getPayloadJson().length() > 300000) {
            throw new IllegalArgumentException("数据快照过大，无法收藏");
        }
        Long target = boardId != null ? boardId : ensureDefaultBoard(user).getId();
        requireBoard(user.getUserId(), target);
        item.setBoardId(target);
        item.setQuestion(truncate(item.getQuestion(), 1000));
        item.setSqlText(truncate(item.getSqlText(), 4000));
        item.setChartType(truncate(item.getChartType(), 20));
        item.setCreateBy(user.getUserId());
        itemDao.insert(item);
        log.info("ChatBI board item added: board={} chartType={} owner={}",
                target, item.getChartType(), user.getUserId());
        return item;
    }

    public void removeItem(String userId, Long itemId) {
        if (itemId == null) {
            throw new IllegalArgumentException("图表项ID不能为空");
        }
        if (itemDao.deleteByIdAndOwner(itemId, userId) == 0) {
            throw new IllegalArgumentException("图表项不存在或无权访问: " + itemId);
        }
    }

    public void updateItemPayload(String userId, Long itemId, String chartType, String payloadJson) {
        if (itemId == null) {
            throw new IllegalArgumentException("图表项ID不能为空");
        }
        if (isBlank(chartType) || !CHART_TYPES.contains(chartType)) {
            throw new IllegalArgumentException("不支持的图表类型: " + chartType);
        }
        if (isBlank(payloadJson)) {
            throw new IllegalArgumentException("数据快照不能为空");
        }
        if (payloadJson.length() > 300000) {
            throw new IllegalArgumentException("数据快照过大，无法更新");
        }
        if (itemDao.updatePayload(itemId, userId, truncate(chartType, 20), payloadJson, userId) == 0) {
            throw new IllegalArgumentException("图表项不存在或无权访问: " + itemId);
        }
    }

    public Map<String, Object> counts(String userId) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("count", boardDao.countByOwner(userId));
        map.put("itemCount", boardDao.countItemsByOwner(userId));
        return map;
    }

    /** 首次收藏时自动创建「我的看板」；看板管理页已下线，不再对外提供新建/删除看板接口。 */
    private ChatBiBoard ensureDefaultBoard(ChatBiUser user) {
        ChatBiBoard exist = boardDao.findFirstByOwner(user.getUserId());
        if (exist != null) {
            return exist;
        }
        ChatBiBoard board = new ChatBiBoard();
        board.setTitle(DEFAULT_BOARD);
        board.setOwnerUserId(user.getUserId());
        board.setOwnerUserName(user.getUserName());
        board.setCreateBy(user.getUserId());
        boardDao.insert(board);
        return board;
    }

    private void requireBoard(String userId, Long boardId) {
        if (boardId == null) {
            throw new IllegalArgumentException("看板ID不能为空");
        }
        if (boardDao.findByIdAndOwner(boardId, userId) == null) {
            throw new IllegalArgumentException("看板不存在或无权访问: " + boardId);
        }
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() > max ? s.substring(0, max) : s;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
