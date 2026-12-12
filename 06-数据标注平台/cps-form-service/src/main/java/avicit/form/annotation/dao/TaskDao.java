package avicit.form.annotation.dao;

import avicit.form.annotation.entity.AnAnnotation;
import avicit.form.annotation.dto.WorkloadItem;
import avicit.form.annotation.entity.AnTask;
import avicit.form.annotation.entity.AnTaskItem;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

/** 任务、任务包、标注结果 DAO（XML: dao/TaskMapper.xml）。 */
public interface TaskDao {

    // ---------- 任务 ----------
    List<AnTask> selectMarket(@Param("keyword") String keyword,
                              @Param("dataType") String dataType,
                              @Param("offset") int offset,
                              @Param("pageSize") int pageSize);

    long countMarket(@Param("keyword") String keyword, @Param("dataType") String dataType);

    List<AnTask> selectPage(@Param("keyword") String keyword,
                            @Param("status") String status,
                            @Param("publisherId") String publisherId,
                            @Param("offset") int offset,
                            @Param("pageSize") int pageSize);

    long countPage(@Param("keyword") String keyword,
                   @Param("status") String status,
                   @Param("publisherId") String publisherId);

    AnTask selectById(@Param("id") Long id);

    int insert(AnTask task);

    int update(AnTask task);

    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("operator") String operator);

    int publish(@Param("id") Long id, @Param("operator") String operator);

    /** 依据任务包实时重算 TOTAL/CLAIMED/DONE/PASSED 四个汇总数 */
    int refreshCounters(@Param("taskId") Long taskId);

    // ---------- 任务包 ----------
    int insertItem(AnTaskItem item);

    /** 草稿阶段调整单价/积分时，同步到尚未领取的任务包 */
    int updateItemAmounts(@Param("taskId") Long taskId,
                          @Param("price") java.math.BigDecimal price,
                          @Param("point") java.math.BigDecimal point);

    List<AnTaskItem> selectItemsPage(@Param("taskId") Long taskId,
                                     @Param("status") String status,
                                     @Param("assigneeId") String assigneeId,
                                     @Param("offset") int offset,
                                     @Param("pageSize") int pageSize);

    long countItems(@Param("taskId") Long taskId,
                    @Param("status") String status,
                    @Param("assigneeId") String assigneeId);

    AnTaskItem selectItemById(@Param("itemId") Long itemId);

    /** 工作台/质检：一次联查任务、模板、样本 */
    AnTaskItem selectWorkItem(@Param("itemId") Long itemId);

    List<Long> selectPendingItemIds(@Param("taskId") Long taskId, @Param("limit") int limit);

    /** 条件更新：仅当仍为 PENDING 时才领取成功（并发安全） */
    int claimItem(@Param("itemId") Long itemId,
                  @Param("assigneeId") String assigneeId,
                  @Param("assigneeName") String assigneeName);

    int countUserItems(@Param("taskId") Long taskId, @Param("userId") String userId);

    int saveDraft(@Param("itemId") Long itemId,
                  @Param("draftJson") String draftJson,
                  @Param("assigneeId") String assigneeId);

    /** 预标注/模型结果写入草稿：不校验领取人，由管理端调用 */
    int prefillDraft(@Param("itemId") Long itemId,
                     @Param("draftJson") String draftJson);

    int submitItem(@Param("itemId") Long itemId,
                   @Param("resultJson") String resultJson,
                   @Param("versionNo") Integer versionNo);

    int reviewItem(@Param("itemId") Long itemId,
                   @Param("status") String status,
                   @Param("qcUserId") String qcUserId,
                   @Param("qcUserName") String qcUserName,
                   @Param("remark") String remark,
                   @Param("score") java.math.BigDecimal score);

    int acceptItems(@Param("taskId") Long taskId, @Param("operator") String operator);

    /** 验收前取质检通过的任务包（用于逐条记积分） */
    List<AnTaskItem> selectItemsForAccept(@Param("taskId") Long taskId);

    List<WorkloadItem> selectWorkload(@Param("assigneeId") String assigneeId);

    List<AnTaskItem> selectSettleable(@Param("userId") String userId,
                                      @Param("periodStart") Date periodStart,
                                      @Param("periodEnd") Date periodEnd);

    int markSettled(@Param("taskItemId") Long taskItemId, @Param("settlementId") Long settlementId);

    List<AnTaskItem> selectMyItems(@Param("userId") String userId,
                                   @Param("status") String status,
                                   @Param("statusGroup") String statusGroup,
                                   @Param("offset") int offset,
                                   @Param("pageSize") int pageSize);

    long countMyItems(@Param("userId") String userId,
                      @Param("status") String status,
                      @Param("statusGroup") String statusGroup);

    AnTaskItem selectNextWorkItem(@Param("userId") String userId);

    List<Map<String, Object>> selectMyTasks(@Param("userId") String userId);

    // ---------- 标注结果版本 ----------
    int insertAnnotation(AnAnnotation annotation);

    int updateAnnotationStatus(@Param("taskItemId") Long taskItemId,
                               @Param("versionNo") Integer versionNo,
                               @Param("status") String status,
                               @Param("qcRemark") String qcRemark);

    List<AnAnnotation> selectAnnotations(@Param("taskItemId") Long taskItemId);
}
