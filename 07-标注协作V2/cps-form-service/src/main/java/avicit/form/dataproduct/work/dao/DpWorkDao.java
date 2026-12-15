package avicit.form.dataproduct.work.dao;

import avicit.form.dataproduct.work.domain.DpQcReview;
import avicit.form.dataproduct.work.domain.DpSubmission;
import avicit.form.dataproduct.work.domain.DpTask;
import avicit.form.dataproduct.work.domain.DpWorkItem;
import avicit.form.dataproduct.work.dto.DpWorkItemView;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 任务 / 工作项 / 提交 / 质检 DAO（XML: work/dao/DpWorkMapper.xml）。 */
public interface DpWorkDao {

    List<DpTask> selectTaskPage(@Param("keyword") String keyword,
                                @Param("status") String status,
                                @Param("dataType") String dataType,
                                @Param("taskType") String taskType,
                                @Param("offset") int offset,
                                @Param("pageSize") int pageSize);

    long countTask(@Param("keyword") String keyword,
                   @Param("status") String status,
                   @Param("dataType") String dataType,
                   @Param("taskType") String taskType);

    List<Map<String, Object>> selectTaskTypeSummary(@Param("keyword") String keyword,
                                                   @Param("status") String status,
                                                   @Param("dataType") String dataType);

    DpTask selectTaskById(@Param("id") Long id);

    int countTaskCode(@Param("code") String code);

    int insertTask(DpTask task);

    int publishTask(@Param("id") Long id, @Param("operator") String operator);

    int updateTaskStatus(@Param("id") Long id,
                         @Param("status") String status,
                         @Param("operator") String operator);

    /** 按工作项重算任务计数（总数/预算/领取/提交/通过/验收）。 */
    int refreshTaskCounters(@Param("id") Long id);

    /** 幂等生成单个工作项：已存在 (TASK_ID, ITEM_ID, SLOT=1) 时跳过。 */
    int insertWorkItem(DpWorkItem workItem);

    List<DpWorkItemView> selectTaskWorkItemsPage(@Param("taskId") Long taskId,
                                                 @Param("status") String status,
                                                 @Param("offset") int offset,
                                                 @Param("pageSize") int pageSize);

    long countTaskWorkItems(@Param("taskId") Long taskId, @Param("status") String status);

    List<DpWorkItemView> selectPoolPage(@Param("taskId") Long taskId,
                                        @Param("keyword") String keyword,
                                        @Param("taskType") String taskType,
                                        @Param("offset") int offset,
                                        @Param("pageSize") int pageSize);

    long countPool(@Param("taskId") Long taskId,
                   @Param("keyword") String keyword,
                   @Param("taskType") String taskType);

    List<Map<String, Object>> selectPoolSummary(@Param("taskId") Long taskId,
                                                @Param("keyword") String keyword);

    List<DpWorkItemView> selectMinePage(@Param("userId") String userId,
                                        @Param("status") String status,
                                        @Param("taskType") String taskType,
                                        @Param("offset") int offset,
                                        @Param("pageSize") int pageSize);

    long countMine(@Param("userId") String userId,
                   @Param("status") String status,
                   @Param("taskType") String taskType);

    List<Map<String, Object>> selectMineSummary(@Param("userId") String userId,
                                                @Param("status") String status);

    DpWorkItemView selectWorkItemView(@Param("id") Long id);

    int claimWorkItem(@Param("id") Long id,
                      @Param("userId") String userId,
                      @Param("userName") String userName);

    int countUserClaimed(@Param("taskId") Long taskId, @Param("userId") String userId);

    int saveDraft(@Param("id") Long id, @Param("draftJson") String draftJson);

    int markSubmitted(@Param("id") Long id,
                      @Param("submissionId") Long submissionId);

    int markQcPassed(@Param("id") Long id);

    int markQcRejected(@Param("id") Long id);

    int markAccepted(@Param("id") Long id);

    Integer selectMaxSubmissionVersion(@Param("workItemId") Long workItemId);

    int insertSubmission(DpSubmission submission);

    DpSubmission selectSubmissionById(@Param("id") Long id);

    List<DpSubmission> selectSubmissions(@Param("workItemId") Long workItemId);

    int updateSubmissionStatus(@Param("id") Long id,
                               @Param("status") String status,
                               @Param("qcRemark") String qcRemark);

    int insertEvent(@Param("workItemId") Long workItemId,
                    @Param("fromStatus") String fromStatus,
                    @Param("toStatus") String toStatus,
                    @Param("action") String action,
                    @Param("operatorId") String operatorId,
                    @Param("operatorName") String operatorName,
                    @Param("remark") String remark);

    List<Map<String, Object>> selectEvents(@Param("workItemId") Long workItemId);

    int insertQcReview(DpQcReview review);

    List<DpWorkItemView> selectQcPendingPage(@Param("taskId") Long taskId,
                                             @Param("taskType") String taskType,
                                             @Param("offset") int offset,
                                             @Param("pageSize") int pageSize);

    long countQcPending(@Param("taskId") Long taskId, @Param("taskType") String taskType);

    List<Map<String, Object>> selectQcPendingSummary(@Param("taskId") Long taskId);

    /** 构建发布物：任务下已质检通过/已验收且有提交记录的工作项。 */
    List<DpWorkItem> selectReleasableWorkItems(@Param("taskId") Long taskId);

    int setWorkItemAmounts(@Param("id") Long id,
                           @Param("priceAmount") java.math.BigDecimal priceAmount,
                           @Param("pointAmount") java.math.BigDecimal pointAmount);

    List<DpWorkItem> selectItemWorkItems(@Param("taskId") Long taskId, @Param("itemId") Long itemId);

    List<Map<String, Object>> selectItemSubmissions(@Param("taskId") Long taskId,
                                                    @Param("itemId") Long itemId);

    int countConsensus(@Param("taskId") Long taskId,
                       @Param("itemId") Long itemId,
                       @Param("metric") String metric);

    int insertConsensus(@Param("taskId") Long taskId,
                        @Param("itemId") Long itemId,
                        @Param("metric") String metric,
                        @Param("score") java.math.BigDecimal score,
                        @Param("detailJson") String detailJson);

    int updateConsensus(@Param("taskId") Long taskId,
                        @Param("itemId") Long itemId,
                        @Param("metric") String metric,
                        @Param("score") java.math.BigDecimal score,
                        @Param("detailJson") String detailJson);
}
