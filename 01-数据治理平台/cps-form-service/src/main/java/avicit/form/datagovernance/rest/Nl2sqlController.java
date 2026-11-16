package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dto.Nl2sqlFavoriteNameUpdateRequest;
import avicit.form.datagovernance.dto.Nl2sqlQueryRequest;
import avicit.form.datagovernance.service.Nl2sqlService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/form/nl2sql")
public class Nl2sqlController {

    @Autowired
    private Nl2sqlService nl2sqlService;

    /**
     * 自然语言转 SQL 查询
     */
    @PostMapping("/query")
    public ApiResponse<Map<String, Object>> executeNaturalLanguageQuery(
            @RequestBody @Valid Nl2sqlQueryRequest request) {
        // question 非空校验已由 @NotBlank 完成；直接调用 Service 的 DTO 重载方法
        Map<String, Object> result = nl2sqlService.executeQuery(request);
        return ApiResponse.of(
                Boolean.TRUE.equals(result.get("success")),
                (Map<String, Object>) result.get("data"),
                (String) result.get("message"));
    }

    /**
     * 自然语言转 SQL 查询（兼容别名 /ask）
     */
    @PostMapping("/ask")
    public ApiResponse<Map<String, Object>> ask(
            @RequestBody @Valid Nl2sqlQueryRequest request) {
        return executeNaturalLanguageQuery(request);
    }

    /**
     * 获取历史查询记录
     */
    @GetMapping("/history")
    public ApiResponse<List<Map<String, Object>>> getQueryHistory(
            @RequestHeader(value = "X-User-Id", defaultValue = "SYSTEM") String userId,
            @RequestParam(defaultValue = "20") int limit) {
        return ApiResponse.success(nl2sqlService.getQueryHistory(userId, limit));
    }

    /**
     * 收藏查询
     */
    @PostMapping("/favorite/{queryId}")
    public ApiResponse<?> favoriteQuery(
            @RequestHeader(value = "X-User-Id", defaultValue = "SYSTEM") String userId,
            @PathVariable Long queryId) {
        nl2sqlService.favoriteQuery(userId, queryId);
        return ApiResponse.success("收藏成功");
    }

    /**
     * 取消收藏查询
     */
    @DeleteMapping("/favorite/{queryId}")
    public ApiResponse<?> unfavoriteQuery(
            @RequestHeader(value = "X-User-Id", defaultValue = "SYSTEM") String userId,
            @PathVariable Long queryId) {
        nl2sqlService.unfavoriteQuery(userId, queryId);
        return ApiResponse.success("取消收藏成功");
    }

    /**
     * 获取收藏查询列表
     */
    @GetMapping("/favorites")
    public ApiResponse<List<Map<String, Object>>> getFavorites(
            @RequestHeader(value = "X-User-Id", defaultValue = "SYSTEM") String userId) {
        return ApiResponse.success(nl2sqlService.getFavorites(userId));
    }

    /**
     * 更新收藏查询的备注名称
     */
    @PutMapping("/favorites/{id}")
    public ApiResponse<?> updateFavoriteName(
            @RequestHeader(value = "X-User-Id", defaultValue = "SYSTEM") String userId,
            @PathVariable Long id,
            @RequestBody @Valid Nl2sqlFavoriteNameUpdateRequest request) {
        // favoriteName 非空校验已由 @NotBlank 完成
        String name = request.getFavoriteName();
        nl2sqlService.updateFavoriteName(id, userId, name);
        return ApiResponse.success("更新成功");
    }

    /**
     * 取消收藏查询
     */
    @DeleteMapping("/favorites/{id}")
    public ApiResponse<?> deleteFavorite(
            @RequestHeader(value = "X-User-Id", defaultValue = "SYSTEM") String userId,
            @PathVariable Long id) {
        nl2sqlService.deleteFavorite(id, userId);
        return ApiResponse.success("取消收藏成功");
    }

    /**
     * 获取推荐问题
     */
    @GetMapping("/suggestions")
    public ApiResponse<List<String>> getQuestionSuggestions() {
        return ApiResponse.success(nl2sqlService.getQuestionSuggestions());
    }
}
