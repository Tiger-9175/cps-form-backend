package avicit.form.chatbi.dao;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 指标卡片语义资产读取/维护；表不存在时由服务层降级。 */
@DS("lcqd")
public interface ChatBiMetricCardDao {

    List<Map<String, Object>> findAliases();

    List<Map<String, Object>> findPhrases();

    List<Map<String, Object>> findFields();

    List<Map<String, Object>> findValues();

    List<Map<String, Object>> findNegatives();

    List<Map<String, Object>> findAliasesByMetric(@Param("metricCode") String metricCode);

    List<Map<String, Object>> findPhrasesByMetric(@Param("metricCode") String metricCode);

    List<Map<String, Object>> findNegativesByMetric(@Param("metricCode") String metricCode);

    List<Map<String, Object>> findFieldsByMetric(@Param("metricCode") String metricCode);

    List<Map<String, Object>> findValuesByMetric(@Param("metricCode") String metricCode);

    int insertAlias(@Param("metricCode") String metricCode,
                    @Param("alias") String alias,
                    @Param("source") String source,
                    @Param("createdBy") String createdBy);

    int deleteAlias(@Param("id") Long id, @Param("metricCode") String metricCode);

    int countAliasInOtherMetric(@Param("alias") String alias,
                                @Param("metricCode") String metricCode);

    int insertPhrase(@Param("metricCode") String metricCode,
                     @Param("question") String question,
                     @Param("intent") String intent,
                     @Param("expectedOperator") String expectedOperator,
                     @Param("createdBy") String createdBy);

    int deletePhrase(@Param("id") Long id, @Param("metricCode") String metricCode);

    int insertNegative(@Param("metricCode") String metricCode,
                       @Param("question") String question,
                       @Param("reason") String reason,
                       @Param("createdBy") String createdBy);

    int deleteNegative(@Param("id") Long id, @Param("metricCode") String metricCode);

    int updateField(@Param("metricCode") String metricCode,
                    @Param("fieldName") String fieldName,
                    @Param("fieldType") String fieldType,
                    @Param("role") String role,
                    @Param("unit") String unit,
                    @Param("aliases") String aliases,
                    @Param("nullable") String nullable,
                    @Param("sortNo") Integer sortNo);

    int insertField(@Param("metricCode") String metricCode,
                    @Param("fieldName") String fieldName,
                    @Param("fieldType") String fieldType,
                    @Param("role") String role,
                    @Param("unit") String unit,
                    @Param("aliases") String aliases,
                    @Param("nullable") String nullable,
                    @Param("sortNo") Integer sortNo);

    int deleteField(@Param("id") Long id, @Param("metricCode") String metricCode);

    int insertValue(@Param("metricCode") String metricCode,
                    @Param("fieldName") String fieldName,
                    @Param("value") String value,
                    @Param("aliases") String aliases);

    int deleteValue(@Param("id") Long id, @Param("metricCode") String metricCode);
}
