package avicit.form.agentmarket.rest;

import avicit.form.agentmarket.common.ApiResponse;
import avicit.form.agentmarket.common.PageResult;
import avicit.form.agentmarket.dto.AgentRegisterRequest;
import avicit.form.agentmarket.dto.AgentReviewRequest;
import avicit.form.agentmarket.entity.AgentEvent;
import avicit.form.agentmarket.entity.AgentReview;
import avicit.form.agentmarket.entity.AgentTag;
import avicit.form.agentmarket.entity.DataAgent;
import avicit.form.agentmarket.service.AgentAnalyticsService;
import avicit.form.agentmarket.service.AgentMarketService;
import avicit.form.agentmarket.service.AgentPermissionService;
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

import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 智能体市场 Controller
 *
 * <p>提供智能体的注册（绑定 Dify 应用）、列表、详情、上下架与使用（流式对话）接口。
 * 统一前缀 {@code /api/form/agent-market}。</p>
 *
 * @author agentmarket Team
 * @since 2026-10-22
 */
// bean 名显式指定：与内网其他项目合并部署时，避免同名类撞 bean 名
@RestController("agentMarketController")
@RequestMapping("/api/form/agent-market")
public class AgentMarketController {

    private final AgentMarketService agentMarketService;

    private final AgentPermissionService agentPermissionService;

    /** 三期分析：事件埋点 / 日汇总重算 / 周报 */
    private final AgentAnalyticsService agentAnalyticsService;

    public AgentMarketController(
        AgentMarketService agentMarketService,
        AgentPermissionService agentPermissionService,
        AgentAnalyticsService agentAnalyticsService) {
        this.agentMarketService = agentMarketService;
        this.agentPermissionService = agentPermissionService;
        this.agentAnalyticsService = agentAnalyticsService;
    }

    /** 历史兜底值：识别不到用户时曾被写入，现一律拒绝 */
    private static final String ANONYMOUS = "anonymous";

    private static final org.slf4j.Logger DIAG =
            org.slf4j.LoggerFactory.getLogger(AgentMarketController.class);

    /**
     * 收藏相关接口的身份诊断日志。
     *
     * <p>排查「不同账号共用收藏」时，唯一可信的是【服务端收到的身份】——
     * 前端 Console 看到的不等于真正发出的头。日志统一带
     * {@code [AGENT-MARKET-DIAG]} 前缀，便于 grep。</p>
     */
    private void diag(String endpoint, String userId, javax.servlet.http.HttpServletRequest request) {
        try {
            String token = request.getHeader("X-Access-Token");
            String cookie = request.getHeader("Cookie");
            DIAG.info("[AGENT-MARKET-DIAG] endpoint={}, uid={}, uname={}, tokenHead={}, cookieLen={}, referer={}",
                    endpoint, userId, request.getHeader("X-User-Name"),
                    token == null ? "null" : token.substring(0, Math.min(24, token.length())),
                    cookie == null ? 0 : cookie.length(),
                    request.getHeader("Referer"));
        } catch (Exception e) {
            // 诊断日志失败绝不能影响业务
        }
    }

    /** 当前登录用户 ID（从 X-User-Id 头取并解码），取不到返回 null */
    private String currentUserId() {
        return AgentRequestHeaders.decode(AgentRequestHeaders.get("X-User-Id"));
    }

    /**
     * 当前用户是否为智能体市场管理员。
     *
     * <p>按【用户】判定（平台角色 AIGC / 平台管理员 / 白名单），不再只看
     * {@code X-Platform: admin} 请求头——后者与具体用户无关且客户端可伪造。</p>
     */
    private boolean isAdmin() {
        return agentPermissionService.isAdmin(currentUserId());
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    /**
     * 判断当前请求是否无法识别真实用户。
     *
     * <p>收藏表存在唯一索引 (AGENT_ID, USER_ID)、评价表 USER_ID NOT NULL，
     * 一旦缺失 X-User-Id 就兜底 anonymous，所有匿名请求会挤在同一条记录上，
     * 数据不可信且不可收敛。故改为：识别不到直接返回明确错误，由前端提示重新登录。</p>
     */
    private boolean isAnonymous(String userId) {
        return isBlank(userId) || ANONYMOUS.equalsIgnoreCase(userId.trim());
    }

    /**
     * 智能体分页列表。
     *
     * <p>GET /api/form/agent-market/list</p>
     */
    @GetMapping("/list")
    public ApiResponse<List<DataAgent>> list(@RequestParam(defaultValue = "1") int pageNum,
                                             @RequestParam(defaultValue = "12") int pageSize,
                                             @RequestParam(required = false) String keyword,
                                             @RequestParam(required = false) String category,
                                             @RequestParam(required = false) String status,
                                             @RequestParam(required = false) String publisherId,
                                             @RequestParam(required = false) String orderBy,
                                             @RequestParam(required = false) String scope,
                                             @RequestParam(defaultValue = "false") boolean nativeOnly,
                                             @RequestHeader(value = "X-User-Id", required = false) String userId) {
        // 维护页使用 scope=all。普通市场列表沿用原生目录，超市卡片由平台目录提供。
        if ("all".equalsIgnoreCase(scope)) {
            agentPermissionService.requireCatalogMenu();
        }
        String effectivePublisherId = "all".equalsIgnoreCase(scope) ? null : publisherId;
        PageResult<DataAgent> page = agentMarketService.list(pageNum, pageSize, keyword, category, status,
                effectivePublisherId, orderBy, nativeOnly || !"all".equalsIgnoreCase(scope));
        return ApiResponse.page(page.getItems(), (int) page.getTotal(), page.getPageNum(), page.getPageSize());
    }

    /**
     * 智能体详情。
     *
     * <p>GET /api/form/agent-market/detail/{id}</p>
     */
    @GetMapping("/detail/{id}")
    public ApiResponse<DataAgent> detail(@PathVariable Long id) {
        DataAgent agent = agentMarketService.detail(id);
        // 漏斗第一步：查看详情（用户动作，只记一次点击，不影响详情接口性能）
        if (agent != null) {
            agentAnalyticsService.record(AgentEvent.TYPE_DETAIL_VIEW, id, agent.getAgentName(),
                    currentUserId(), AgentRequestHeaders.decode(AgentRequestHeaders.get("X-User-Name")), null, null, null);
        }
        return ApiResponse.success(agent);
    }

    /**
     * 当前登录用户在智能体市场的身份与权限。
     *
     * <p>GET /api/form/agent-market/me</p>
     *
     * <p>前端据此决定「我的智能体 / 管理入口 / 用量看板」等管理功能的显隐，
     * 避免普通用户看到入口后点进去才被拒。判定在服务端按用户角色完成。</p>
     */
    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me() {
        String userId = currentUserId();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", userId);
        data.put("userName", AgentRequestHeaders.decode(AgentRequestHeaders.get("X-User-Name")));
        data.put("admin", isAdmin());
        return ApiResponse.success(data);
    }

    /**
     * 在“我的智能体”菜单中注册智能体或超市应用。
     *
     * <p>POST /api/form/agent-market/register</p>
     */
    @PostMapping("/register")
    public ApiResponse<Long> register(@RequestBody @Valid AgentRegisterRequest request,
                                      @RequestHeader(value = "X-User-Name", required = false) String userName) {
        String userId = agentPermissionService.requireCatalogMenu();
        if (DataAgent.MODE_MARKET_TOOL.equalsIgnoreCase(
                request.getAccessMode() == null ? "" : request.getAccessMode().trim())) {
            request.setPublisherId(userId);
            request.setPublisherName(null);
            userName = avicit.platform6.core.context.ThreadContextHelper.getUserName();
        }
        // 发布人未显式指定时，以当前登录用户（X-User-Id）为准，供「我的智能体」按发布人过滤
        if (request.getPublisherId() == null || request.getPublisherId().trim().isEmpty()) {
            request.setPublisherId(userId.trim());
        }
        // 发布人姓名取服务端收到的 X-User-Name（真实登录人），不再用 ID 顶替
        String publisherRealName = AgentRequestHeaders.decode(userName);
        if (request.getPublisherName() == null || request.getPublisherName().trim().isEmpty()) {
            request.setPublisherName(isBlank(publisherRealName) ? request.getPublisherId() : publisherRealName);
        }
        Long id = agentMarketService.register(request);
        return ApiResponse.success(id, "注册成功");
    }

    @GetMapping("/market-settings")
    public ApiResponse<Map<String, Object>> marketSettings(@RequestParam(required = false) Long id) {
        agentPermissionService.requireCatalogMenu();
        return ApiResponse.success(agentMarketService.marketSettings(id));
    }

    /**
     * 编辑智能体的基础信息与访问配置。
     *
     * <p>PUT /api/form/agent-market/{id}</p>
     */
    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id,
                                 @RequestBody AgentRegisterRequest request) {
        String userId = agentPermissionService.requireCatalogMenu();
        agentMarketService.update(id, userId, request);
        return ApiResponse.success("更新成功");
    }

    /**
     * 删除智能体（物理删除）。
     *
     * <p>DELETE /api/form/agent-market/{id}</p>
     */
    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        agentPermissionService.requireCatalogMenu();
        agentMarketService.delete(id);
        return ApiResponse.success("删除成功");
    }

    /**
     * 发布智能体。
     *
     * <p>POST /api/form/agent-market/{id}/publish</p>
     */
    @PostMapping("/{id}/publish")
    public ApiResponse<?> publish(@PathVariable Long id) {
        agentPermissionService.requireCatalogMenu();
        agentMarketService.publish(id);
        return ApiResponse.success("发布成功");
    }

    /**
     * 下架智能体。
     *
     * <p>POST /api/form/agent-market/{id}/offline</p>
     */
    @PostMapping("/{id}/offline")
    public ApiResponse<?> offline(@PathVariable Long id) {
        agentPermissionService.requireCatalogMenu();
        agentMarketService.offline(id);
        return ApiResponse.success("下架成功");
    }

    /**
     * 使用智能体（SSE 流式对话），携带该智能体绑定的 appKey 转发 Dify。
     *
     * <p>POST /api/form/agent-market/{id}/chat</p>
     */
    @PostMapping(value = "/{id}/chat", produces = "text/event-stream;charset=UTF-8")
    public void chat(@PathVariable Long id,
                     @RequestHeader(value = "X-User-Id", required = false) String userId,
                     @RequestHeader(value = "X-User-Name", required = false) String userName,
                     @RequestBody Map<String, String> body,
                     HttpServletResponse response) {
        response.setContentType("text/event-stream;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        String question = body.get("question");
        agentMarketService.chat(id, question, userId, AgentRequestHeaders.decode(userName), response);
    }

    /**
     * 使用智能体（阻塞模式，返回完整结果），用于试对话面板。
     *
     * <p>POST /api/form/agent-market/{id}/chat-blocking</p>
     */
    @PostMapping("/{id}/chat-blocking")
    public ApiResponse<Map<String, Object>> chatBlocking(@PathVariable Long id,
                                                         @RequestHeader(value = "X-User-Id", required = false) String userId,
                                                         @RequestHeader(value = "X-User-Name", required = false) String userName,
                                                         @RequestBody Map<String, String> body) {
        return ApiResponse.success(
                agentMarketService.chatBlocking(id, body.get("question"), userId, AgentRequestHeaders.decode(userName)));
    }

    /**
     * 记录智能体使用次数（用户通过 iframe 打开智能体使用时调用）。
     *
     * <p>POST /api/form/agent-market/{id}/use</p>
     */
    @PostMapping("/{id}/use")
    public ApiResponse<?> use(@PathVariable Long id,
                              @RequestHeader(value = "X-User-Id", required = false) String userId,
                              @RequestHeader(value = "X-User-Name", required = false) String userName) {
        agentMarketService.recordUse(id, userId, AgentRequestHeaders.decode(userName));
        return ApiResponse.success("已记录使用");
    }

    /**
     * 用量看板（仅管理端）：KPI + 趋势 + 失败归因 + 智能体健康分 + 多轮深度
     * + Top 用户 + 渠道 + 时段 + 最近失败。
     *
     * <p>GET /api/form/agent-market/stats?days=7&amp;startDate=&amp;endDate=&amp;agentId=&amp;channel=&amp;status=</p>
     *
     * <p>兼容旧调用：只传 days 时行为与旧版一致（时间窗），但口径已剔除 IFRAME。</p>
     */
    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> stats(@RequestParam(defaultValue = "7") int days,
                                                  @RequestParam(required = false) String startDate,
                                                  @RequestParam(required = false) String endDate,
                                                  @RequestParam(required = false) Long agentId,
                                                  @RequestParam(required = false) String channel,
                                                  @RequestParam(required = false) String status,
                                                  @RequestParam(required = false) String deptId) {
        // 访问控制由门户菜单权限承担；deptId 仅作为普通筛选条件
        return ApiResponse.success(
                agentMarketService.stats(days, startDate, endDate, agentId, channel, status, deptId));
    }

    // 说明：平台内不再做角色门禁，访问控制统一交给门户菜单权限（内网策略）。

    /**
     * 看板明细表（仅管理端，分页）。
     *
     * <p>GET /api/form/agent-market/stats/records?pageNum=1&amp;pageSize=20&amp;...</p>
     */
    @GetMapping("/stats/records")
    public ApiResponse<Map<String, Object>> statsRecords(@RequestParam(defaultValue = "1") int pageNum,
                                                         @RequestParam(defaultValue = "20") int pageSize,
                                                         @RequestParam(required = false) String startDate,
                                                         @RequestParam(required = false) String endDate,
                                                         @RequestParam(required = false) Long agentId,
                                                         @RequestParam(required = false) String channel,
                                                         @RequestParam(required = false) String status,
                                                         @RequestParam(required = false) String deptId) {
        return ApiResponse.success(agentMarketService.statsRecords(pageNum, pageSize, startDate, endDate,
                agentId, channel, status, deptId));
    }

    /**
     * 看板明细导出（仅管理端，最多 5000 条，前端转 CSV 下载）。
     *
     * <p>GET /api/form/agent-market/stats/export?...</p>
     */
    @GetMapping("/stats/export")
    public ApiResponse<List<Map<String, Object>>> statsExport(@RequestParam(required = false) String startDate,
                                                              @RequestParam(required = false) String endDate,
                                                              @RequestParam(required = false) Long agentId,
                                                              @RequestParam(required = false) String channel,
                                                              @RequestParam(required = false) String status,
                                                              @RequestParam(required = false) String deptId) {
        return ApiResponse.success(
                agentMarketService.statsExport(startDate, endDate, agentId, channel, status, deptId));
    }

    /**
     * 重算日汇总（仅管理端）。用于补历史或修复汇总数据；幂等。
     *
     * <p>POST /api/form/agent-market/stats/rebuild?days=30</p>
     */
    @PostMapping("/stats/rebuild")
    public ApiResponse<Map<String, Object>> statsRebuild(@RequestParam(defaultValue = "30") int days) {
        int d = Math.min(Math.max(days, 1), 31);
        LocalDate to = LocalDate.now().minusDays(1);
        LocalDate from = to.minusDays(d - 1L);
        int done = agentAnalyticsService.rebuild(from, to);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("from", from.toString());
        data.put("to", to.toString());
        data.put("days", done);
        return ApiResponse.success(data, "已重算 " + done + " 天");
    }

    /**
     * 用量周报（仅管理端）：直接给出可复制进汇报的文本结论。
     *
     * <p>GET /api/form/agent-market/stats/weekly?days=7</p>
     */
    @GetMapping("/stats/weekly")
    public ApiResponse<Map<String, Object>> statsWeekly(@RequestParam(defaultValue = "7") int days) {
        Map<String, Object> stats = agentMarketService.stats(days, null, null, null, null, null, null);
        List<String> lines = new ArrayList<>();

        Map<String, Object> overview = asMap(stats.get("overview"));
        lines.add(String.format("· 对话调用 %s 次，成功率 %s%%，活跃用户 %s 人，覆盖智能体 %s 个。",
                overview.get("total"), overview.get("successRate"),
                overview.get("userCount"), overview.get("agentCount")));
        lines.add(String.format("· 中位耗时 %sms，P95 %sms；首字平均 %sms。",
                overview.get("p50CostMs"), overview.get("p95CostMs"),
                numText(overview.get("avgTtftMs"))));

        List<Map<String, Object>> agents = asList(stats.get("agents"));
        if (!agents.isEmpty()) {
            StringBuilder top = new StringBuilder("· 调用量 Top3：");
            for (int i = 0; i < Math.min(3, agents.size()); i++) {
                Map<String, Object> a = agents.get(i);
                top.append(i > 0 ? "；" : "").append(a.get("agentName"))
                        .append("（").append(a.get("total")).append(" 次，成功率 ").append(a.get("successRate")).append("%）");
            }
            lines.add(top.append("。").toString());
        }

        List<Map<String, Object>> fails = asList(stats.get("failCategories"));
        if (!fails.isEmpty()) {
            StringBuilder fb = new StringBuilder("· 失败 Top：");
            for (int i = 0; i < Math.min(2, fails.size()); i++) {
                Map<String, Object> f = fails.get(i);
                fb.append(i > 0 ? "；" : "").append(f.get("label")).append(" ").append(f.get("count")).append(" 次");
            }
            lines.add(fb.append("。").toString());
        }

        List<Map<String, Object>> alerts = asList(stats.get("alerts"));
        long high = alerts.stream().filter(a -> "HIGH".equals(a.get("level"))).count();
        lines.add(String.format("· 待处理告警 %d 条（高优先级 %d 条）。", alerts.size(), high));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("range", stats.get("range"));
        result.put("lines", lines);
        result.put("alerts", alerts);
        return ApiResponse.success(result);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        return value instanceof Map ? (Map<String, Object>) value : new LinkedHashMap<>();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> asList(Object value) {
        return value instanceof List ? (List<Map<String, Object>>) value : new ArrayList<>();
    }

    private String numText(Object value) {
        if (value == null) {
            return "-";
        }
        long n = 0L;
        try {
            n = Math.round(Double.parseDouble(String.valueOf(value)));
        } catch (Exception ignored) {
            return "-";
        }
        return n > 0 ? String.valueOf(n) : "-";
    }

    /**
     * 收藏智能体（幂等）。
     *
     * <p>POST /api/form/agent-market/{id}/favorite</p>
     */
    @PostMapping("/{id}/favorite")
    public ApiResponse<?> favorite(@PathVariable Long id,
                                   @RequestHeader(value = "X-User-Id", required = false) String userId,
                                   javax.servlet.http.HttpServletRequest request) {
        diag("favorite", userId, request);
        if (isAnonymous(userId)) {
            return ApiResponse.fail("无法识别当前登录用户，请重新登录后再收藏");
        }
        agentMarketService.favorite(id, userId.trim());
        return ApiResponse.success("收藏成功");
    }

    /**
     * 取消收藏智能体（幂等）。
     *
     * <p>POST /api/form/agent-market/{id}/unfavorite</p>
     */
    @PostMapping("/{id}/unfavorite")
    public ApiResponse<?> unfavorite(@PathVariable Long id,
                                     @RequestHeader(value = "X-User-Id", required = false) String userId,
                                     javax.servlet.http.HttpServletRequest request) {
        diag("unfavorite", userId, request);
        if (isAnonymous(userId)) {
            return ApiResponse.fail("无法识别当前登录用户，请重新登录后再操作");
        }
        agentMarketService.unfavorite(id, userId.trim());
        return ApiResponse.success("已取消收藏");
    }

    /**
     * 是否已收藏。
     *
     * <p>GET /api/form/agent-market/{id}/favorite-status</p>
     */
    @GetMapping("/{id}/favorite-status")
    public ApiResponse<Boolean> favoriteStatus(@PathVariable Long id,
                                               @RequestHeader(value = "X-User-Id", required = false) String userId,
                                               javax.servlet.http.HttpServletRequest request) {
        diag("favorite-status", userId, request);
        // 查询态不强校验：识别不到用户按「未收藏」返回，避免打断页面渲染
        if (isAnonymous(userId)) {
            return ApiResponse.success(Boolean.FALSE);
        }
        return ApiResponse.success(agentMarketService.isFavorite(id, userId.trim()));
    }

    /**
     * 我的收藏列表。
     *
     * <p>GET /api/form/agent-market/my-favorites</p>
     */
    @GetMapping("/my-favorites")
    public ApiResponse<List<DataAgent>> myFavorites(@RequestHeader(value = "X-User-Id", required = false) String userId,
                                                    javax.servlet.http.HttpServletRequest request) {
        diag("my-favorites", userId, request);
        // 识别不到用户返回空列表：绝不能把 anonymous 名下的收藏当成「我的收藏」返回
        if (isAnonymous(userId)) {
            return ApiResponse.success(new java.util.ArrayList<DataAgent>());
        }
        return ApiResponse.success(agentMarketService.myFavorites(userId.trim()));
    }

    /**
     * 提交评分评论（1~5 星 + 可选评论）。
     *
     * <p>POST /api/form/agent-market/{id}/review</p>
     */
    @PostMapping("/{id}/review")
    public ApiResponse<?> review(@PathVariable Long id,
                                 @RequestHeader(value = "X-User-Id", required = false) String userId,
                                 @RequestHeader(value = "X-User-Name", required = false) String userName,
                                 @RequestBody @Valid AgentReviewRequest request) {
        if (isAnonymous(userId)) {
            return ApiResponse.fail("无法识别当前登录用户，请重新登录后再评价");
        }
        agentMarketService.review(id, userId.trim(), AgentRequestHeaders.decode(userName), request);
        return ApiResponse.success("评价成功");
    }

    /**
     * 查询某智能体的评论列表（分页）。
     *
     * <p>GET /api/form/agent-market/{id}/reviews</p>
     */
    @GetMapping("/{id}/reviews")
    public ApiResponse<List<AgentReview>> reviews(@PathVariable Long id,
                                                  @RequestParam(defaultValue = "1") int pageNum,
                                                  @RequestParam(defaultValue = "10") int pageSize) {
        PageResult<AgentReview> page = agentMarketService.listReviews(id, pageNum, pageSize);
        return ApiResponse.page(page.getItems(), (int) page.getTotal(), page.getPageNum(), page.getPageSize());
    }

    /**
     * 查询某顶级评论的回复列表（按时间升序）。
     *
     * <p>GET /api/form/agent-market/{id}/reviews/{reviewId}/replies</p>
     */
    @GetMapping("/{id}/reviews/{reviewId}/replies")
    public ApiResponse<List<AgentReview>> reviewReplies(@PathVariable Long id,
                                                       @PathVariable Long reviewId) {
        return ApiResponse.success(agentMarketService.listReplies(id, reviewId));
    }

    /**
     * 标签（分类）列表。
     *
     * <p>GET /api/form/agent-market/tags</p>
     */
    @GetMapping("/tags")
    public ApiResponse<List<AgentTag>> tags() {
        return ApiResponse.success(agentMarketService.listTags());
    }

    /**
     * 新增标签（分类），仅限管理端。
     *
     * <p>POST /api/form/agent-market/tags</p>
     */
    @PostMapping("/tags")
    public ApiResponse<AgentTag> addTag(@RequestBody Map<String, String> body) {
        agentPermissionService.requireCatalogMenu();
        return ApiResponse.success(agentMarketService.addTag(body.get("tagName")), "新增成功");
    }

    /**
     * 删除标签（分类），仅限管理端。
     *
     * <p>DELETE /api/form/agent-market/tags/{id}</p>
     */
    @DeleteMapping("/tags/{id}")
    public ApiResponse<?> deleteTag(@PathVariable Long id) {
        agentPermissionService.requireCatalogMenu();
        agentMarketService.deleteTag(id);
        return ApiResponse.success("删除成功");
    }

    /**
     * 更新标签（重命名 / 调整排序），仅限管理端。
     *
     * <p>PUT /api/form/agent-market/tags/{id}</p>
     */
    @PutMapping("/tags/{id}")
    public ApiResponse<?> updateTag(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        agentPermissionService.requireCatalogMenu();
        String tagName = body.get("tagName") == null ? null : String.valueOf(body.get("tagName"));
        Integer sort = null;
        Object sortObj = body.get("sort");
        if (sortObj != null) {
            sort = Integer.valueOf(String.valueOf(sortObj));
        }
        agentMarketService.updateTag(id, tagName, sort);
        return ApiResponse.success("保存成功");
    }
}
