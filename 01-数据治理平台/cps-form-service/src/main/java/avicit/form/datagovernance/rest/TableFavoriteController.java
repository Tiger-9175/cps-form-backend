package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.service.TableFavoriteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户表收藏控制器
 * 提供收藏的增删查功能，复用 DB 中已有的用户信息（不新建用户体系）
 *
 * @since V3.2.0
 */
@RestController
@RequestMapping("/api/form/catalog/favorite")
public class TableFavoriteController {

    @Autowired
    private TableFavoriteService tableFavoriteService;

    /**
     * 查询我的收藏列表
     */
    @GetMapping("/list")
    public Object list(@RequestParam("userName") String userName) {
        return tableFavoriteService.listFavorites(userName);
    }

    /**
     * 收藏表（幂等）
     */
    @PostMapping("/{tableName}")
    public Object add(@PathVariable String tableName,
                      @RequestParam("userName") String userName) {
        tableFavoriteService.addFavorite(userName, tableName);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "收藏成功");
        return result;
    }

    /**
     * 取消收藏
     */
    @DeleteMapping("/{tableName}")
    public Object remove(@PathVariable String tableName,
                         @RequestParam("userName") String userName) {
        tableFavoriteService.removeFavorite(userName, tableName);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "已取消收藏");
        return result;
    }

    /**
     * 检查是否已收藏
     */
    @GetMapping("/check/{tableName}")
    public Object check(@PathVariable String tableName,
                        @RequestParam("userName") String userName) {
        boolean favorited = tableFavoriteService.isFavorited(userName, tableName);
        Map<String, Object> result = new HashMap<>();
        result.put("favorited", favorited);
        return result;
    }
}
