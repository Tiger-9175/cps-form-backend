package avicit.form.annotation.dao;

import avicit.form.annotation.entity.AnFeedback;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 反馈 DAO（XML: dao/FeedbackMapper.xml）。 */
public interface FeedbackDao {

    int insert(AnFeedback feedback);

    AnFeedback selectById(@Param("id") Long id);

    List<AnFeedback> selectPage(@Param("status") String status,
                                @Param("releaseId") Long releaseId,
                                @Param("keyword") String keyword,
                                @Param("offset") int offset,
                                @Param("pageSize") int pageSize);

    long countPage(@Param("status") String status,
                   @Param("releaseId") Long releaseId,
                   @Param("keyword") String keyword);

    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("operator") String operator);

    int updateTaskLink(@Param("id") Long id,
                       @Param("taskId") Long taskId,
                       @Param("status") String status,
                       @Param("operator") String operator);

    int deleteById(@Param("id") Long id);
}
