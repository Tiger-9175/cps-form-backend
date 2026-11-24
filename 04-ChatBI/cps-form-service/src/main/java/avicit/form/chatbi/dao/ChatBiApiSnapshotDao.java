package avicit.form.chatbi.dao;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** API 契约测试快照。 */
@DS("lcqd")
public interface ChatBiApiSnapshotDao {

    int insert(@Param("contractId") Long contractId,
               @Param("sourceRef") String sourceRef,
               @Param("status") String status,
               @Param("schemaHash") String schemaHash,
               @Param("columnsJson") String columnsJson,
               @Param("sampleJson") String sampleJson,
               @Param("rowCount") Long rowCount,
               @Param("latencyMs") Long latencyMs,
               @Param("message") String message,
               @Param("checkedBy") String checkedBy);

    Map<String, Object> latest(@Param("sourceRef") String sourceRef);

    List<Map<String, Object>> history(@Param("sourceRef") String sourceRef,
                                      @Param("limit") int limit);

    List<Map<String, Object>> summary();
}
