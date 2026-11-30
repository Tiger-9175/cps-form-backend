package avicit.form.annotation.dao;

import avicit.form.annotation.entity.AnQcRecord;
import avicit.form.annotation.entity.AnTaskItem;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 质检 DAO（XML: dao/QcMapper.xml）。 */
public interface QcDao {

    List<AnTaskItem> selectPendingPage(@Param("taskId") Long taskId,
                                       @Param("keyword") String keyword,
                                       @Param("offset") int offset,
                                       @Param("pageSize") int pageSize);

    long selectPendingCount(@Param("taskId") Long taskId, @Param("keyword") String keyword);

    int insertRecord(AnQcRecord record);

    List<AnQcRecord> selectRecords(@Param("taskItemId") Long taskItemId);

    Map<String, Object> selectQcStats(@Param("qcUserId") String qcUserId);
}
