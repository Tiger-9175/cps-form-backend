package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.dto.Nl2sqlQueryRequest;
import avicit.form.datagovernance.dao.BusinessMetaDao;
import avicit.form.datagovernance.dao.Nl2sqlHistoryDao;
import avicit.form.datagovernance.entity.BusinessTerm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 自然语言转SQL服务
 *
 * <p>功能描述：</p>
 * <ul>
 *   <li>自然语言问题转SQL查询（NL2SQL）</li>
 *   <li>SQL安全校验（仅允许SELECT查询）</li>
 *   <li>查询历史记录管理</li>
 *   <li>查询收藏功能</li>
 * </ul>
 *
 * @author 系统生成
 * @since 2026-07-04
 */
@Service
@DS("lcqd")
public class Nl2sqlService {

    private static final Logger log = LoggerFactory.getLogger(Nl2sqlService.class);

    /** 最大返回结果行数 */
    @Value("${datagov.nl2sql.max-rows:1000}")
    private int maxResultRows;

    /** SQL危险关键字列表，用于安全校验 */
    private static final String[] DANGEROUS_KEYWORDS = {
            "DROP", "TRUNCATE", "ALTER", "GRANT", "REVOKE",
            "DELETE", "INSERT", "UPDATE", "MERGE", "EXEC", "EXECUTE",
            "CREATE", "REPLACE", "COMMIT", "ROLLBACK", "SAVEPOINT"
    };

    @Autowired(required = false)
    private DeepSeekService deepSeekService;

    @Autowired
    private Nl2sqlHistoryDao nl2sqlHistoryDao;

    @Autowired
    private BusinessMetaDao businessMetaDao;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 自然语言提问并执行查询。
     *
     * <p>将用户的自然语言问题转换为SQL语句，执行查询并返回结果，同时记录查询历史。</p>
     * <p>流程：生成SQL → 安全校验 → 添加行数限制 → 执行查询 → 记录历史。</p>
     *
     * @param question 用户的自然语言问题，不能为空
     * @param userId 用户ID
     * @return 查询结果 Map，包含 id、question、generatedSql、executedSql、status、
     *         errorMessage、resultCount、executionTime、data 等字段
     * @throws IllegalArgumentException 如果 question 为空或 SQL 校验不通过
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> askQuestion(String question, String userId) {
        log.info("NL2SQL 查询，用户: {}, 问题: {}", userId, question);

        if (question == null || question.trim().isEmpty()) {
            throw new IllegalArgumentException("问题不能为空");
        }

        String generatedSql = "";
        String executedSql = "";
        int resultCount = 0;
        List<Map<String, Object>> resultList = new ArrayList<>();
        String status = "SUCCESS";
        String errorMessage = "";
        long startTime = System.currentTimeMillis();

        try {
            // 1. 生成SQL
            generatedSql = generateSql(question);
            log.info("生成的 SQL: {}", generatedSql);

            // 2. 校验SQL安全性（仅允许SELECT）
            validateSelectSql(generatedSql);

            // 3. 添加行数限制
            executedSql = addRowLimit(generatedSql, maxResultRows);
            log.info("执行的 SQL: {}", executedSql);

            // 4. 执行查询
            resultList = jdbcTemplate.queryForList(executedSql);
            resultCount = resultList.size();

            log.info("查询完成，结果行数: {}", resultCount);

        } catch (Exception e) {
            status = "FAILED";
            errorMessage = e.getMessage();
            log.error("NL2SQL 查询失败: {}", errorMessage, e);
        }

        long executionTime = System.currentTimeMillis() - startTime;

        // 记录查询历史
        Map<String, Object> record = new HashMap<>();
        record.put("userId", userId);
        record.put("question", question);
        record.put("generatedSql", generatedSql);
        record.put("executedSql", executedSql);
        record.put("resultCount", resultCount);
        record.put("isFavorite", 0);
        record.put("favoriteName", "");
        record.put("status", status);
        record.put("errorMessage", errorMessage);
        record.put("executionTime", (int) executionTime);

        nl2sqlHistoryDao.insert(record);

        // 构建返回结果
        Map<String, Object> result = new HashMap<>();
        result.put("id", record.get("ID"));
        result.put("question", question);
        result.put("generatedSql", generatedSql);
        result.put("executedSql", executedSql);
        result.put("status", status);
        result.put("errorMessage", errorMessage);
        result.put("resultCount", resultCount);
        result.put("executionTime", executionTime);
        result.put("data", resultList);

        return result;
    }

    /**
     * 获取当前用户的查询历史记录（分页）。
     *
     * <p>包含成功和失败的查询记录，按时间倒序排列。</p>
     * <p>分页参数小于等于0时，自动修正为合法值（pageNum=1, pageSize=20）。</p>
     *
     * @param userId 用户ID
     * @param pageNum 页码，从1开始
     * @param pageSize 每页条数
     * @return 分页结果 Map，包含 list、total、pageNum、pageSize 字段
     */
    public Map<String, Object> getHistory(String userId, int pageNum, int pageSize) {
        log.info("查询历史记录，用户: {}, 页码: {}, 每页大小: {}", userId, pageNum, pageSize);

        if (pageNum <= 0) pageNum = 1;
        if (pageSize <= 0) pageSize = 20;

        int offset = (pageNum - 1) * pageSize;
        List<Map<String, Object>> list = nl2sqlHistoryDao.selectHistoryList(userId, offset, pageSize);
        int total = nl2sqlHistoryDao.countHistory(userId);

        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", total);
        result.put("pageNum", pageNum);
        result.put("pageSize", pageSize);

        return result;
    }

    /**
     * 切换查询记录的收藏状态。
     *
     * <p>如果当前为未收藏状态（isFavorite=0），则切换为已收藏（isFavorite=1）；</p>
     * <p>如果当前为已收藏状态，则取消收藏（isFavorite=0）。</p>
     *
     * @param id 历史记录ID
     * @param userId 用户ID，用于权限校验
     * @throws IllegalArgumentException 如果指定的历史记录不存在
     */
    @Transactional(rollbackFor = Exception.class)
    public void toggleFavorite(Long id, String userId) {
        log.info("收藏/取消收藏，ID: {}, 用户: {}", id, userId);

        Map<String, Object> record = nl2sqlHistoryDao.selectById(id);
        if (record == null) {
            throw new IllegalArgumentException("记录不存在: " + id);
        }

        // 切换收藏状态
        int currentFavorite = record.get("isFavorite") != null ? ((Number) record.get("isFavorite")).intValue() : 0;
        int newFavorite = currentFavorite == 1 ? 0 : 1;

        nl2sqlHistoryDao.updateFavorite(id, userId, newFavorite);
    }

    /**
     * 获取当前用户的所有收藏查询列表。
     *
     * <p>返回所有 isFavorite=1 的历史查询记录，按时间倒序排列。</p>
     *
     * @param userId 用户ID
     * @return 收藏的查询记录列表，无收藏时返回空列表
     */
    public List<Map<String, Object>> getFavorites(String userId) {
        log.info("获取收藏列表，用户: {}", userId);
        return nl2sqlHistoryDao.selectFavorites(userId);
    }

    /**
     * 更新收藏查询的备注名称。
     *
     * <p>用户可以给收藏的查询添加一个自定义名称，方便后续识别和查找。</p>
     * <p>如果 favoriteName 为 null，则存储为空字符串。</p>
     *
     * @param id 历史记录ID
     * @param userId 用户ID，用于权限校验
     * @param favoriteName 新的收藏备注名称，可为 null
     * @throws IllegalArgumentException 如果指定的历史记录不存在
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateFavoriteName(Long id, String userId, String favoriteName) {
        log.info("更新收藏备注名称，ID: {}, 用户: {}, 名称: {}", id, userId, favoriteName);

        Map<String, Object> record = nl2sqlHistoryDao.selectById(id);
        if (record == null) {
            throw new IllegalArgumentException("记录不存在: " + id);
        }

        nl2sqlHistoryDao.updateFavoriteName(id, userId, favoriteName != null ? favoriteName : "");
    }

    /**
     * 取消收藏
     *
     * <p>将收藏状态置为未收藏（FAVORITED=0），保留查询历史记录。</p>
     *
     * @param id 历史记录ID
     * @param userId 用户ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteFavorite(Long id, String userId) {
        log.info("取消收藏，ID: {}, 用户: {}", id, userId);

        Map<String, Object> record = nl2sqlHistoryDao.selectById(id);
        if (record == null) {
            throw new IllegalArgumentException("记录不存在: " + id);
        }

        nl2sqlHistoryDao.deleteFavorite(id, userId);
    }

    /**
     * 统计用户的收藏查询数量
     *
     * @param userId 用户ID
     * @return 收藏查询总数
     */
    public int countFavorites(String userId) {
        log.debug("统计收藏查询数, userId={}", userId);
        return nl2sqlHistoryDao.countFavorites(userId);
    }

    // ========== Controller 兼容方法 ==========

    public Map<String, Object> executeQuery(Map<String, Object> params) {
        String question = (String) params.getOrDefault("question", "");
        String userId = (String) params.getOrDefault("userId", "system");
        return askQuestion(question, userId);
    }

    /**
     * 自然语言查询执行（DTO 入参重载）
     * <p>内部将 DTO 转 Map 后委托给原 Map 方法，保持兼容。
     * dataSource/topK/useCache 透传至 Map，由后续逻辑按需消费。</p>
     *
     * @param request 自然语言查询请求 DTO
     * @return 查询结果 Map
     */
    public Map<String, Object> executeQuery(Nl2sqlQueryRequest request) {
        Map<String, Object> params = new HashMap<>();
        params.put("question", request.getQuestion());
        if (request.getDataSource() != null) {
            params.put("dataSource", request.getDataSource());
        }
        if (request.getTopK() != null) {
            params.put("topK", request.getTopK());
        }
        if (request.getUseCache() != null) {
            params.put("useCache", request.getUseCache());
        }
        return executeQuery(params);
    }

    public List<Map<String, Object>> getQueryHistory(String userId, int pageSize) {
        Map<String, Object> history = getHistory(userId, 1, pageSize);
        Object list = history.get("list");
        return list != null ? (List<Map<String, Object>>) list : new ArrayList<>();
    }

    public void favoriteQuery(String userId, Long historyId) {
        toggleFavorite(historyId, userId);
    }

    public void unfavoriteQuery(String userId, Long historyId) {
        toggleFavorite(historyId, userId);
    }

    /**
     * 获取QuestionSuggestions。
     *
     * @return List<String> 结果列表
     */
    public List<String> getQuestionSuggestions() {
        List<String> suggestions = new ArrayList<>(10);
        suggestions.add("查询所有表的列表");
        suggestions.add("显示最近一周的变更记录");
        suggestions.add("查看数据质量报告摘要");
        suggestions.add("查询未修复的数据质量问题数量");
        if (businessMetaDao != null) {
            try {
                List<Map<String, Object>> tables = businessMetaDao.getAllTables();
                int added = 0;
                for (Map<String, Object> t : tables) {
                    if (added >= 5) break;
                    String name = (String) t.get("tableName");
                    if (name != null) {
                        suggestions.add("查询表 " + name + " 的所有数据");
                        added++;
                    }
                }
            } catch (Exception e) {
                log.debug("获取表名用于建议失败: {}", e.getMessage());
            }
        }
        return suggestions;
    }

    /**
     * 生成SQL语句
     *
     * <p>调用AI服务将自然语言问题转换为SQL语句。</p>
     *
     * @param question 自然语言问题
     * @return 生成的SQL语句
     * @throws RuntimeException 如果AI服务不可用
     */
    private String generateSql(String question) {
        if (deepSeekService == null || !deepSeekService.isServiceAvailable()) {
            throw new DataGovernanceException("AI服务不可用，请先配置 DeepSeek API");
        }

        // 获取已审核的业务术语作为参考
        String businessTerms = getApprovedBusinessTermsText();
        String prompt = buildNl2sqlPrompt(question, businessTerms);

        String response = deepSeekService.callChatCompletion(prompt);
        return extractSql(response);
    }

    /**
     * 构建NL2SQL提示词
     *
     * @param question 用户问题
     * @param businessTerms 业务术语参考
     * @return 完整的提示词
     */
    private String buildNl2sqlPrompt(String question, String businessTerms) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("你是一个 Oracle SQL 专家。请根据用户的自然语言问题，生成准确的 Oracle SQL 查询语句。\n\n");
        prompt.append("要求：\n");
        prompt.append("1. 只生成 SELECT 查询语句，禁止任何其他类型的SQL语句\n");
        prompt.append("2. 表名和字段名使用大写下划线命名（UPPER_SNAKE_CASE）\n");
        prompt.append("3. SQL语句必须是合法的 Oracle SQL\n");
        prompt.append("4. 只输出 SQL 语句，不要解释说明，不要添加 markdown 格式\n");
        prompt.append("5. 不要包含分号结尾\n\n");

        // 添加业务术语参考
        if (businessTerms != null && !businessTerms.isEmpty()) {
            prompt.append("业务术语参考（已审核通过）：\n");
            prompt.append(businessTerms);
            prompt.append("\n\n");
        }

        prompt.append("用户问题：\n").append(question).append("\n\n");
        prompt.append("请直接输出 SQL 语句：");

        return prompt.toString();
    }

    /**
     * 获取已审核通过的业务术语文本
     *
     * <p>将业务术语格式化为文本，供AI生成SQL时参考。</p>
     *
     * @return 业务术语文本
     */
    private String getApprovedBusinessTermsText() {
        try {
            List<BusinessTerm> terms = businessMetaDao.getApprovedBusinessTerms();
            if (terms == null || terms.isEmpty()) {
                return "";
            }

            StringBuilder sb = new StringBuilder();
            for (BusinessTerm term : terms) {
                String termName = term.getTermName() != null ? term.getTermName() : "";
                String termDesc = term.getDefinition() != null ? term.getDefinition() : "";
                String relatedTables = term.getRelatedTables() != null ? term.getRelatedTables() : "";
                String relatedColumns = term.getRelatedColumns() != null ? term.getRelatedColumns() : "";

                if (!termName.isEmpty()) {
                    sb.append("- ").append(termName);
                    if (!termDesc.isEmpty()) {
                        sb.append("：").append(termDesc);
                    }
                    if (!relatedTables.isEmpty()) {
                        sb.append("（相关表：").append(relatedTables);
                        if (!relatedColumns.isEmpty()) {
                            sb.append("，相关字段：").append(relatedColumns);
                        }
                        sb.append("）");
                    }
                    sb.append("\n");
                }
            }
            return sb.toString();
        } catch (Exception e) {
            log.warn("获取业务术语失败: {}", e.getMessage());
            return "";
        }
    }

    /**
     * 从AI响应中提取SQL语句
     *
     * <p>支持提取markdown代码块中的SQL，去除分号结尾。</p>
     *
     * @param responseText AI响应文本
     * @return 提取的SQL语句
     */
    private String extractSql(String responseText) {
        if (responseText == null || responseText.isEmpty()) return "";

        String text = responseText.trim();

        // 尝试从markdown代码块中提取
        if (text.contains("```")) {
            int start = text.indexOf("```sql");
            if (start == -1) start = text.indexOf("```");
            if (start >= 0) {
                start = text.indexOf("\n", start) + 1;
                int end = text.indexOf("```", start);
                if (end > start) {
                    text = text.substring(start, end).trim();
                }
            }
        }

        // 去除分号结尾
        text = text.replace(";", "").trim();

        return text;
    }

    /**
     * 校验SELECT SQL安全性
     *
     * <p>只允许SELECT查询语句，禁止其他危险操作。</p>
     *
     * @param sql 待校验的SQL语句
     * @throws IllegalArgumentException 如果SQL不是合法的SELECT查询
     */
    private void validateSelectSql(String sql) {
        if (sql == null || sql.trim().isEmpty()) {
            throw new IllegalArgumentException("生成的SQL语句为空");
        }

        String upperSql = sql.toUpperCase().trim();

        // 必须以SELECT开头
        if (!upperSql.startsWith("SELECT")) {
            throw new IllegalArgumentException("只允许 SELECT 查询语句");
        }

        // 检查是否包含危险关键字
        for (String keyword : DANGEROUS_KEYWORDS) {
            Pattern p = Pattern.compile("\\b" + keyword + "\\b");
            if (p.matcher(upperSql).find()) {
                throw new IllegalArgumentException("SQL包含危险操作: " + keyword + "，仅允许 SELECT 查询");
            }
        }
    }

    /**
     * 为SQL添加行数限制
     *
     * <p>使用Oracle的ROWNUM方式限制返回行数，如SQL中已包含ROWNUM则不处理。</p>
     *
     * @param sql 原始SQL
     * @param limit 最大行数
     * @return 添加了行数限制的SQL
     */
    private String addRowLimit(String sql, int limit) {
        String upperSql = sql.toUpperCase().trim();

        // 已包含ROWNUM则不处理
        if (upperSql.contains("ROWNUM")) {
            return sql;
        }

        return "SELECT * FROM (" + sql + ") WHERE ROWNUM <= " + limit;
    }
}
