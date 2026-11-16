package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.entity.WatermarkTraceLog;

public interface IWatermarkTraceLogService extends IService<WatermarkTraceLog> {

    /** 按水印 ID 分页查询溯源日志 */
    PageResult<WatermarkTraceLog> pageByWatermark(Long watermarkId, int pageNum, int pageSize);

    /**
     * 按水印内容溯源，返回命中的日志（未命中返回 null）。
     * @param markContent 水印内容，支持片段（内部先精确后模糊匹配）
     */
    WatermarkTraceLog trace(String markContent);
}
