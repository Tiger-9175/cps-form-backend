package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.service.QueryHistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 查询历史控制器
 * 提供查询历史列表、单条删除、清空全部接口
 *
 * @author datagovernance Team
 * @since V3.8.0
 */
@RestController
@RequestMapping("/api/form/query-history")
public class QueryHistoryController {

    @Autowired
    private QueryHistoryService queryHistoryService;

    /**
     * 分页获取查询历史列表
     *
     * @param userName 用户名
     * @param pageNum  页码
     * @param pageSize 每页大小
     * @return 分页历史列表
     */
    @GetMapping("/list")
    public ApiResponse<Map<String, Object>> listHistory(
            @RequestParam(required = false) String userName,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        Map<String, Object> data = queryHistoryService.listHistory(userName, pageNum, pageSize);
        return ApiResponse.success(data);
    }

    /**
     * 删除单条查询历史记录
     *
     * @param id 记录 ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Object> deleteHistory(@PathVariable Long id) {
        boolean deleted = queryHistoryService.deleteHistory(id);
        if (deleted) {
            return ApiResponse.success("删除成功");
        }
        return ApiResponse.fail("记录不存在");
    }

    /**
     * 清空指定用户的所有查询历史
     *
     * @param userName 用户名
     * @return 操作结果
     */
    @DeleteMapping("/clear")
    public ApiResponse<Map<String, Object>> clearHistory(
            @RequestParam(required = false) String userName) {
        int count = queryHistoryService.clearHistory(userName);
        Map<String, Object> data = new java.util.HashMap<>();
        data.put("clearedCount", count);
        return ApiResponse.success(data);
    }
}
