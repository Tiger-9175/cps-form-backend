package avicit.form.chatbinext.service;

import avicit.form.chatbinext.conversation.ConversationState;
import avicit.form.chatbinext.conversation.ConversationStore;
import avicit.form.chatbinext.conversation.FollowUpResolver;
import avicit.form.chatbinext.dto.AskResponse;
import avicit.form.chatbinext.dto.GeneratedSql;
import avicit.form.chatbinext.dto.GuardResult;
import avicit.form.chatbinext.dto.QueryResult;
import avicit.form.chatbinext.dto.RepairResult;
import avicit.form.chatbinext.semantic.SemanticDataset;
import avicit.form.chatbinext.semantic.SemanticRegistry;
import avicit.form.chatbinext.sql.HybridSqlGenerator;
import avicit.form.chatbinext.sql.LlmSqlGenerator;
import avicit.form.chatbinext.sql.PilotSqlGenerator;
import avicit.form.chatbinext.sql.SqlExecutionService;
import avicit.form.chatbinext.sql.SqlGuard;
import avicit.form.chatbinext.sql.SqlRepairService;
import org.springframework.stereotype.Service;

@Service("chatBiNextAskService")
public class AskService {

    private final HybridSqlGenerator hybridGenerator;
    private final PilotSqlGenerator ruleGenerator;
    private final LlmSqlGenerator llmGenerator;
    private final SqlGuard guard;
    private final SqlExecutionService executor;
    private final SqlRepairService repairService;
    private final SemanticRegistry registry;
    private final ConversationStore conversationStore;
    private final FollowUpResolver followUpResolver;

    public AskService(HybridSqlGenerator hybridGenerator,
                      PilotSqlGenerator ruleGenerator,
                      LlmSqlGenerator llmGenerator,
                      SqlGuard guard,
                      SqlExecutionService executor,
                      SqlRepairService repairService,
                      SemanticRegistry registry,
                      ConversationStore conversationStore,
                      FollowUpResolver followUpResolver) {
        this.hybridGenerator = hybridGenerator;
        this.ruleGenerator = ruleGenerator;
        this.llmGenerator = llmGenerator;
        this.guard = guard;
        this.executor = executor;
        this.repairService = repairService;
        this.registry = registry;
        this.conversationStore = conversationStore;
        this.followUpResolver = followUpResolver;
    }

    public AskResponse ask(String question) {
        return ask(question, null, null);
    }

    public AskResponse ask(String question, String engine) {
        return ask(question, engine, null);
    }

    public AskResponse ask(String question, String engine, String sessionId) {
        long start = System.currentTimeMillis();
        ConversationState context = sessionId == null ? null : conversationStore.get(sessionId);
        FollowUpResolver.Resolution resolution = followUpResolver.resolve(question, context);
        String effectiveQuestion = resolution.getQuestion();
        AskResponse response = new AskResponse();
        response.setQuestion(question);
        response.setSessionId(sessionId);
        response.setResolvedQuestion(effectiveQuestion);
        response.setInherited(resolution.isInherited());
        String mode = engine == null ? "auto" : engine.trim().toLowerCase();
        try {
            String unsupported = unsupportedReason(effectiveQuestion);
            if (unsupported != null || registry.search(effectiveQuestion).isEmpty()) {
                response.setSuccess(false);
                response.setEngine(mode);
                response.setError(unsupported == null
                        ? "未找到匹配的试点数据集，请确认问题涉及的数据是否已接入"
                        : unsupported);
                response.setElapsedMs(System.currentTimeMillis() - start);
                return response;
            }
            GeneratedSql generated;
            if ("rule".equals(mode)) {
                generated = ruleGenerator.generate(effectiveQuestion);
                response.setEngine("rule");
            } else if ("llm".equals(mode)) {
                generated = llmGenerator.generate(effectiveQuestion);
                response.setEngine("llm");
            } else {
                generated = hybridGenerator.generate(effectiveQuestion);
                response.setEngine("auto");
            }
            GuardResult checked = guard.validate(generated.getSql(), registry.allowedTables());
            if (!checked.isValid()) {
                RepairResult repair = repairService.repair(effectiveQuestion, generated.getSql(),
                        String.join("；", checked.getErrors()));
                if (repair != null && repair.isRepaired()) {
                    GuardResult recheck = guard.validate(repair.getSql(), registry.allowedTables());
                    if (recheck.isValid()) {
                        checked = recheck;
                        response.setRepaired(true);
                        response.setRepairNote(repair.getNote());
                    }
                }
            }
            if (!checked.isValid()) {
                response.setSuccess(false);
                response.setSql(generated.getSql());
                response.setGuardErrors(checked.getErrors());
                response.setError("SQL 未通过安全校验");
                response.setElapsedMs(System.currentTimeMillis() - start);
                return response;
            }
            String executableSql = checked.getSql();
            QueryResult query;
            try {
                query = executor.execute(executableSql);
            } catch (Exception executionError) {
                RepairResult repair = repairService.repair(effectiveQuestion, executableSql,
                        executionError.getMessage());
                if (repair == null || !repair.isRepaired()) {
                    throw executionError;
                }
                executableSql = repair.getSql();
                query = executor.execute(executableSql);
                response.setRepaired(true);
                response.setRepairNote(repair.getNote());
            }
            response.setSuccess(true);
            response.setDatasetCode(generated.getDatasetCode());
            response.setDatasetName(generated.getDatasetName());
            if (isBlank(response.getDatasetCode())) {
                for (SemanticDataset dataset : registry.search(effectiveQuestion)) {
                    response.setDatasetCode(dataset.getCode());
                    response.setDatasetName(dataset.getName());
                    break;
                }
            }
            updateState(sessionId, effectiveQuestion, executableSql, response);
            response.setSql(executableSql);
            response.setExplanation(generated.getExplanation());
            response.setColumns(query.getColumns());
            response.setRows(query.getRows());
            response.setRowCount(query.getRowCount());
            response.setElapsedMs(System.currentTimeMillis() - start);
            return response;
        } catch (Exception e) {
            response.setSuccess(false);
            response.setError(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
            response.setElapsedMs(System.currentTimeMillis() - start);
            return response;
        }
    }

    private void updateState(String sessionId, String question, String sql, AskResponse response) {
        if (isBlank(sessionId)) {
            return;
        }
        ConversationState state = conversationStore.getOrCreate(sessionId);
        state.setLastQuestion(question);
        state.setDatasetCode(response.getDatasetCode());
        state.setDatasetName(response.getDatasetName());
        state.setLastSql(sql);
        String upper = sql == null ? "" : sql.toUpperCase();
        if (upper.contains("GROUP BY")) {
            state.setLastIntent("GROUP");
        } else if (upper.contains("COUNT(")) {
            state.setLastIntent("COUNT");
        } else {
            state.setLastIntent("LIST");
        }
        state.setTurns(state.getTurns() + 1);
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /** 明确超出试点数据范围的词，避免 LLM 强行生成无关 SQL。 */
    private static String unsupportedReason(String question) {
        String q = question == null ? "" : question;
        for (String word : new String[]{"天气", "工资", "员工", "温度", "不存在的指标"}) {
            if (q.contains(word)) {
                return "试点数据未覆盖「" + word + "」，无法回答";
            }
        }
        return null;
    }
}
