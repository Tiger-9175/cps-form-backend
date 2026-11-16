package avicit.form.resultshare.dao;


import avicit.form.resultshare.common.base.BaseMapper;
import avicit.form.resultshare.entity.ResultAttachment;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * ResultAttachment 基础 CRUD 契约（对应 XML 中同名的 7 个语句）。
 */
public interface ResultAttachmentMapper extends BaseMapper<ResultAttachment> {

    /**
     * 按成果查询未删除附件（del_flag='0'，按 material/uploadTime 排序）。
     *
     * @param resultId 成果主键
     * @return 附件列表
     */
    List<ResultAttachment> selectByResultId(@Param("resultId") Long resultId);

    /**
     * 批量按成果统计各材料类别（fieldKey）的附件数（仅供列表页 highlight，无 N+1）。
     *
     * <p>返回行 key：{@code resultId} / {@code fieldKey} / {@code cnt}。</p>
     *
     * @param resultIds 成果主键集合（调用方须保证非空）
     * @return 统计行列表
     */
    List<Map<String, Object>> countByResultIds(@Param("resultIds") List<Long> resultIds);
}
