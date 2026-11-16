package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.BusinessTerm;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 业务术语数据访问接口
 */
@Mapper
public interface BusinessTermDao {

    /**
     * 根据ID查询业务术语
     */
    BusinessTerm findById(@Param("id") Long id);

    /**
     * 根据状态查询业务术语列表
     */
    List<BusinessTerm> findByStatus(@Param("status") String status);

    /**
     * 根据关键词搜索业务术语
     */
    List<BusinessTerm> search(@Param("keyword") String keyword);

    /**
     * 新增业务术语
     */
    void insert(Map<String, Object> params);

    /**
     * 更新业务术语状态（审批操作）
     */
    void updateStatus(@Param("id") Long id, @Param("status") String status, @Param("approver") String approver, @Param("approvalComment") String approvalComment);

    /**
     * 删除业务术语
     */
    void delete(@Param("id") Long id);

    /**
     * 查询所有已审批通过的业务术语列表
     */
    List<BusinessTerm> findApprovedList();

    /**
     * 按状态和关键词组合查询（SQL 级 AND 过滤 + 分页）
     */
    List<BusinessTerm> findByStatusAndKeyword(@Param("status") String status, @Param("keyword") String keyword, @Param("offset") int offset, @Param("limit") int limit);

    /**
     * 统计状态 + 关键词组合查询的总记录数
     */
    int countByStatusAndKeyword(@Param("status") String status, @Param("keyword") String keyword);

    /**
     * 按状态查询并分页
     */
    List<BusinessTerm> findByStatusPage(@Param("status") String status, @Param("offset") int offset, @Param("limit") int limit);

    /**
     * 统计状态查询的总记录数
     */
    int countByStatus(@Param("status") String status);

    /**
     * 按关键词搜索并分页
     */
    List<BusinessTerm> searchPage(@Param("keyword") String keyword, @Param("offset") int offset, @Param("limit") int limit);

    /**
     * 统计关键词搜索的总记录数
     */
    int countByKeyword(@Param("keyword") String keyword);

    /**
     * 动态条件分页查询业务术语（status / keyword / domainId 均为可选）
     */
    List<BusinessTerm> findPage(Map<String, Object> params);

    /**
     * 动态条件统计业务术语总数（status / keyword / domainId 均为可选）
     */
    int countPage(Map<String, Object> params);

    /**
     * 更新业务术语（按 ID 更新业务字段）
     */
    void update(Map<String, Object> params);
}
