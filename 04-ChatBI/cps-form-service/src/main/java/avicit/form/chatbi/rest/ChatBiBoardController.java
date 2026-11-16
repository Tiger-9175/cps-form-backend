package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.chatbi.entity.ChatBiBoard;
import avicit.form.chatbi.entity.ChatBiBoardItem;
import avicit.form.chatbi.service.ChatBiBoardService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/** 我的看板：全部接口按当前登录用户隔离。 */
@RestController("chatBiBoardController")
@RequestMapping("/api/form/chatbi-board")
public class ChatBiBoardController {

    private final ChatBiBoardService boardService;

    public ChatBiBoardController(ChatBiBoardService boardService) {
        this.boardService = boardService;
    }

    @GetMapping("/list")
    public ApiResponse<List<ChatBiBoard>> list(HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(boardService.list(user.getUserId()));
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @GetMapping("/{id}/items")
    public ApiResponse<List<ChatBiBoardItem>> items(@PathVariable Long id, HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(boardService.items(user.getUserId(), id));
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PostMapping("/item")
    public ApiResponse<ChatBiBoardItem> addItem(@RequestBody ChatBiBoardItem item,
                                                HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            Long boardId = item == null ? null : item.getBoardId();
            return ApiResponse.success(boardService.addItem(user, boardId, item), "收藏成功");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PutMapping("/item/{id}")
    public ApiResponse<Void> updateItem(@PathVariable Long id, @RequestBody ChatBiBoardItem item,
                                        HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            boardService.updateItemPayload(user.getUserId(), id,
                    item == null ? null : item.getChartType(),
                    item == null ? null : item.getPayloadJson());
            return ApiResponse.success("已刷新");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @DeleteMapping("/item/{id}")
    public ApiResponse<Void> removeItem(@PathVariable Long id, HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            boardService.removeItem(user.getUserId(), id);
            return ApiResponse.success("已移除");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    private static String safeMessage(Exception e) {
        String msg = e.getMessage();
        return msg == null || msg.trim().isEmpty() ? e.getClass().getSimpleName() : msg;
    }
}
