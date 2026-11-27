package avicit.form.chatbinext.sql;

import avicit.form.chatbinext.dto.GeneratedSql;
import avicit.form.chatbinext.dto.GuardResult;
import avicit.form.chatbinext.semantic.SemanticRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** LLM 优先，失败/非法时回退规则生成；两者都经过 SQL Guard。 */
@Component("chatBiNextHybridSqlGenerator")
public class HybridSqlGenerator {

    private static final Logger log = LoggerFactory.getLogger(HybridSqlGenerator.class);

    private final PilotSqlGenerator ruleGenerator;
    private final LlmSqlGenerator llmGenerator;
    private final SqlGuard guard;
    private final SemanticRegistry registry;

    public HybridSqlGenerator(PilotSqlGenerator ruleGenerator,
                              LlmSqlGenerator llmGenerator,
                              SqlGuard guard,
                              SemanticRegistry registry) {
        this.ruleGenerator = ruleGenerator;
        this.llmGenerator = llmGenerator;
        this.guard = guard;
        this.registry = registry;
    }

    public GeneratedSql generate(String question) {
        try {
            GeneratedSql generated = llmGenerator.generate(question);
            GuardResult checked = guard.validate(generated.getSql(), registry.allowedTables());
            if (!checked.isValid()) {
                throw new IllegalStateException("LLM SQL 未通过校验: " + checked.getErrors());
            }
            generated.setSql(checked.getSql());
            return generated;
        } catch (Exception e) {
            log.info("ChatBI Next LLM SQL skipped, fallback to rule: {}", e.getMessage());
            return ruleGenerator.generate(question);
        }
    }
}
