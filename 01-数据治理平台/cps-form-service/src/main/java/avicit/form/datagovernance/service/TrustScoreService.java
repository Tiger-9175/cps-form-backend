package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.EntityConvertUtil;
import avicit.form.datagovernance.dao.OracleMetaDao;
import avicit.form.datagovernance.dao.QualityCheckDao;
import avicit.form.datagovernance.dao.RelationConfigDao;
import avicit.form.datagovernance.dao.TableBusinessMetaDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 数据可信度评分服务。
 *
 * <p>基于时效性(30%)、完整性(25%)、准确性(25%)、关系性(20%) 四个维度计算数据可信度评分。
 * 【架构优化】由 TrustScoreController 直调 4 个 DAO 迁移至 Service 层，遵守四层架构规范。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-25
 */
@Service
@DS("lcqd")
public class TrustScoreService {

    private static final Logger log = LoggerFactory.getLogger(TrustScoreService.class);
    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private TableBusinessMetaDao tableBusinessMetaDao;

    @Autowired
    private QualityCheckDao qualityCheckDao;

    @Autowired
    private RelationConfigDao relationConfigDao;

    @Autowired
    private OracleMetaDao oracleMetaDao;

    /**
     * 获取指定表的可信度评分。
     *
     * @param tableName  表名
     * @param tablespace 表空间（可选）
     * @return 包含 total/grade/freshness/completeness/accuracy/relation 的评分 Map
     */
    public Map<String, Object> calculateTrustScore(String tableName, String tablespace) {
        Map<String, Object> score = new HashMap<>();

        CompletableFuture<Double> freshnessFuture = CompletableFuture.supplyAsync(
                () -> calcFreshness(tableName, tablespace));
        CompletableFuture<Double> completenessFuture = CompletableFuture.supplyAsync(
                () -> calcCompleteness(tableName));
        CompletableFuture<Double> accuracyFuture = CompletableFuture.supplyAsync(
                () -> calcAccuracy(tableName));
        CompletableFuture<Double> relationFuture = CompletableFuture.supplyAsync(
                () -> calcRelation(tableName));

        CompletableFuture.allOf(freshnessFuture, completenessFuture, accuracyFuture, relationFuture).join();

        double freshness = freshnessFuture.join();
        double completeness = completenessFuture.join();
        double accuracy = accuracyFuture.join();
        double relation = relationFuture.join();

        int total = (int) Math.round(freshness * 0.3 + completeness * 0.25 + accuracy * 0.25 + relation * 0.2);
        String grade = total >= 80 ? "A" : total >= 60 ? "B" : total >= 40 ? "C" : "D";

        score.put("total", total);
        score.put("grade", grade);
        score.put("freshness", freshness);
        score.put("completeness", completeness);
        score.put("accuracy", accuracy);
        score.put("relation", relation);
        return score;
    }

    private double calcFreshness(String tableName, String tablespace) {
        try {
            Map<String, Object> tabInfo = oracleMetaDao.getTableInfo(tableName, tablespace);
            if (tabInfo != null && tabInfo.get("lastAnalyzed") != null) {
                String lastAnalyzedStr = String.valueOf(tabInfo.get("lastAnalyzed"));
                LocalDateTime lastAnalyzed = LocalDateTime.parse(lastAnalyzedStr, DTF);
                long daysDiff = ChronoUnit.DAYS.between(lastAnalyzed, LocalDateTime.now());
                return daysDiff <= 1 ? 100 : daysDiff <= 7 ? 85 : daysDiff <= 30 ? 60 : daysDiff <= 90 ? 30 : 10;
            }
        } catch (Exception ignored) { /* 数据不可用时返回默认值 */ }
        return 30.0;
    }

    private double calcCompleteness(String tableName) {
        try {
            Map<String, Object> meta = EntityConvertUtil.toMap(
                    tableBusinessMetaDao.findByTableName(tableName));
            if (meta != null) {
                int scoreI = 0;
                if (!isEmpty(meta.get("businessName"))) scoreI += 30;
                if (!isEmpty(meta.get("description"))) scoreI += 25;
                if (!isEmpty(meta.get("tags"))) scoreI += 20;
                if (!isEmpty(meta.get("owner"))) scoreI += 15;
                if (meta.get("domainId") != null) scoreI += 10;
                return Math.min(scoreI, 100.0);
            }
        } catch (Exception ignored) { /* 数据不可用时返回默认值 */ }
        return 30.0;
    }

    private double calcAccuracy(String tableName) {
        try {
            int openIssues = qualityCheckDao.countOpenByTable(tableName);
            return openIssues == 0 ? 100 : openIssues <= 2 ? 75 : openIssues <= 5 ? 50 : openIssues <= 10 ? 25 : 10;
        } catch (Exception ignored) { /* 数据不可用时返回默认值 */ }
        return 50.0;
    }

    private double calcRelation(String tableName) {
        try {
            int approvedCount = relationConfigDao.countApprovedByTable(tableName);
            return approvedCount >= 5 ? 100 : approvedCount >= 2 ? 70 : approvedCount >= 1 ? 40 : 10;
        } catch (Exception ignored) { /* 数据不可用时返回默认值 */ }
        return 30.0;
    }

    private boolean isEmpty(Object val) {
        return val == null || String.valueOf(val).isEmpty();
    }
}
