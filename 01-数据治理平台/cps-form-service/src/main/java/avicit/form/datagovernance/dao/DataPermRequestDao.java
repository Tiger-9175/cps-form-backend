package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.DataPermRequest;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 数据权限申请 DAO
 * <p>STATUS 由外部流程引擎回写，本项目只负责创建和查询。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-23
 */
@Mapper
public interface DataPermRequestDao extends DataPermRequestMapper {

    /** 新增申请 */
    int insert(DataPermRequest request);

    /** 根据ID查询 */
    DataPermRequest findById(@Param("id") Long id);

    /** 根据申请人查询所有申请 */
    List<DataPermRequest> findByApplicant(@Param("applicant") String applicant);

    /** 根据申请人+状态查询 */
    List<DataPermRequest> findByApplicantAndStatus(@Param("applicant") String applicant,
                                                    @Param("status") String status);

    /** 查询所有申请（管理端） */
    List<DataPermRequest> findAll();

    /** 按状态分页查询 */
    List<DataPermRequest> findByStatus(@Param("status") String status);

    /** 外部流程引擎回写审批结果 */
    void updateReviewResult(@Param("id") Long id,
                            @Param("status") String status,
                            @Param("reviewer") String reviewer,
                            @Param("reviewComment") String reviewComment);

    /** 统计某申请人的有效批准数（未过期） */
    int countApprovedByApplicant(@Param("applicant") String applicant,
                                  @Param("objectType") String objectType,
                                  @Param("targetRef") String targetRef);

    /**
     * 查询用户的已审批权限（V3.8.0）
     * @param applicant 申请人
     * @param offset 分页偏移
     * @param limit 分页条数
     * @return 权限列表
     */
    List<DataPermRequest> findApprovedByApplicant(@Param("applicant") String applicant,
                                                   @Param("offset") int offset,
                                                   @Param("limit") int limit);

    /**
     * 统计用户的已审批权限总数（V3.8.0）
     * @param applicant 申请人
     * @return 总数
     */
    int countApprovedByApplicantTotal(@Param("applicant") String applicant);
}
