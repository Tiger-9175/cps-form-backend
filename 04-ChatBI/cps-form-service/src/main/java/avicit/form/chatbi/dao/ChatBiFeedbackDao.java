package avicit.form.chatbi.dao;

import avicit.form.chatbi.dto.ChatBiBadCase;
import avicit.form.chatbi.dto.ChatBiGoldenCase;
import avicit.form.chatbi.entity.ChatBiFeedback;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 回答反馈 DAO。 */
@DS("lcqd")
public interface ChatBiFeedbackDao {

    int upsert(ChatBiFeedback feedback);

    List<ChatBiFeedback> findByConversation(@Param("conversationId") String conversationId,
                                            @Param("userId") String userId);

    List<ChatBiFeedback> findRecent(@Param("rating") String rating,
                                    @Param("limit") int limit);

    List<ChatBiBadCase> findRecentBadCases(@Param("rating") String rating,
                                           @Param("limit") int limit);

    ChatBiBadCase findBadCaseById(@Param("id") Long id);

    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("handledBy") String handledBy);

    int triage(@Param("id") Long id,
               @Param("rootCause") String rootCause,
               @Param("assignee") String assignee,
               @Param("dueTime") String dueTime,
               @Param("handledBy") String handledBy);

    Map<String, Object> stats();

    List<Map<String, Object>> categoryStats();

    int insertGoldenCase(@Param("feedbackId") Long feedbackId,
                         @Param("question") String question,
                         @Param("note") String note,
                         @Param("createdBy") String createdBy,
                         @Param("source") String source);

    int countGoldenByFeedback(@Param("feedbackId") Long feedbackId);

    int goldenActiveCount();

    List<ChatBiGoldenCase> findGoldenCases(@Param("limit") int limit);

    ChatBiGoldenCase findGoldenById(@Param("id") Long id);

    int updateGolden(@Param("id") Long id,
                     @Param("question") String question,
                     @Param("expectedNote") String expectedNote,
                     @Param("expectedOperator") String expectedOperator,
                     @Param("expectedRows") String expectedRows,
                     @Param("expectedColumns") String expectedColumns,
                     @Param("setupQuestions") String setupQuestions,
                     @Param("status") String status,
                     @Param("active") String active,
                     @Param("updatedBy") String updatedBy);

    int updateGoldenRun(@Param("id") Long id,
                        @Param("status") String status,
                        @Param("note") String note,
                        @Param("actualRows") Long actualRows,
                        @Param("hitMode") String hitMode);

    int insertGoldenRun(@Param("batchId") String batchId,
                        @Param("caseId") Long caseId,
                        @Param("question") String question,
                        @Param("pass") String pass,
                        @Param("expectedRows") String expectedRows,
                        @Param("actualRows") Long actualRows,
                        @Param("hitMode") String hitMode,
                        @Param("durationMs") Long durationMs,
                        @Param("errorMsg") String errorMsg);

    Map<String, Object> goldenRunStats();

    List<Map<String, Object>> goldenRunTrend();
}
