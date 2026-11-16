package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.common.base.BaseMapper;
import avicit.form.datagovernance.entity.WatermarkTraceLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface WatermarkTraceLogMapper extends BaseMapper<WatermarkTraceLog> {

    /** 按水印 ID 分页查询溯源日志（前端 GET /watermark-trace-log/by-watermark/{watermarkId}） */
    List<WatermarkTraceLog> selectByWatermark(@Param("watermarkId") Long watermarkId,
                                              @Param("offset") int offset,
                                              @Param("pageSize") int pageSize);

    /** 按水印 ID 统计条数 */
    long countByWatermark(@Param("watermarkId") Long watermarkId);

    /**
     * 按水印内容溯源（前端 POST /watermark-trace-log/trace）。
     * 先精确匹配，未命中再模糊匹配（LIKE '%内容%'），避免用户只粘贴片段时查不到。
     */
    List<WatermarkTraceLog> selectByContent(@Param("markContent") String markContent);
}
