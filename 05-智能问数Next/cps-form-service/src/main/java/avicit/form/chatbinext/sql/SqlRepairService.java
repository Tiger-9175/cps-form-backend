package avicit.form.chatbinext.sql;

import avicit.form.chatbinext.dto.GeneratedSql;
import avicit.form.chatbinext.dto.GuardResult;
import avicit.form.chatbinext.dto.RepairResult;
import avicit.form.chatbinext.semantic.SemanticRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

/**
 * 安全修复：只自动修复结构性 SQL 错误；字段/语义错误优先 LLM，否则显式失败。
 * 不把“修成另一条看似可执行但语义错误”的 SQL 当作成功。
 */
@Service("chatBiNextSqlRepairService")
public class SqlRepairService {

    private static final Logger log = LoggerFactory.getLogger(SqlRepairService.class);
    private static final Pattern FETCH = Pattern.compile(
            "(?is)\\s+FETCH\\s+FIRST\\s+\\d+\\s+ROWS?\\s+ONLY\\s*$");

    private final LlmSqlGenerator llmGenerator;
    private final SqlGuard guard;
    private final SemanticRegistry registry;

    public SqlRepairService(LlmSqlGenerator llmGenerator,
                            SqlGuard guard,
                            SemanticRegistry registry) {
        this.llmGenerator = llmGenerator;
        this.guard = guard;
        this.registry = registry;
    }

    public RepairResult repair(String question, String failedSql, String error) {
        RepairResult result = new RepairResult();
        String structural = stripIncompatibleFetch(failedSql);
        if (structural != null) {
            GuardResult checked = guard.validate(structural, registry.allowedTables());
            if (checked.isValid()) {
                result.setRepaired(true);
                result.setSql(checked.getSql());
                result.setNote("移除不兼容的 FETCH FIRST 后重试");
                return result;
            }
        }
        try {
            GeneratedSql generated = llmGenerator.generate(question, error, failedSql);
            GuardResult checked = guard.validate(generated.getSql(), registry.allowedTables());
            if (checked.isValid()) {
                result.setRepaired(true);
                result.setSql(checked.getSql());
                result.setNote("LLM 修复后重试");
                return result;
            }
            log.info("ChatBI Next LLM repair rejected: {}", checked.getErrors());
        } catch (Exception e) {
            log.info("ChatBI Next LLM repair skipped: {}", e.getMessage());
        }
        return null;
    }

    private static String stripIncompatibleFetch(String sql) {
        if (sql == null) {
            return null;
        }
        String stripped = FETCH.matcher(sql.trim()).replaceFirst("").trim();
        return stripped.equals(sql.trim()) ? null : stripped;
    }
}
