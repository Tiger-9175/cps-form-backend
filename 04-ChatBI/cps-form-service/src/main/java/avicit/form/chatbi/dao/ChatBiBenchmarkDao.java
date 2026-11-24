package avicit.form.chatbi.dao;

import avicit.form.chatbi.entity.ChatBiBenchmarkCase;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** Benchmark 用例与运行记录。 */
@DS("lcqd")
public interface ChatBiBenchmarkDao {

    List<ChatBiBenchmarkCase> findCases(@Param("category") String category);

    ChatBiBenchmarkCase findCaseById(@Param("id") Long id);

    ChatBiBenchmarkCase findByQuestion(@Param("question") String question);

    int insertCase(ChatBiBenchmarkCase item);

    int deleteCase(@Param("id") Long id);

    int insertRun(@Param("batchId") String batchId,
                  @Param("caseId") Long caseId,
                  @Param("question") String question,
                  @Param("status") String status,
                  @Param("actualMetric") String actualMetric,
                  @Param("actualRows") Long actualRows,
                  @Param("actualColumns") String actualColumns,
                  @Param("message") String message,
                  @Param("elapsedMs") Long elapsedMs);

    List<Map<String, Object>> findRuns(@Param("batchId") String batchId,
                                       @Param("limit") int limit);

    List<Map<String, Object>> categorySummary();
}
