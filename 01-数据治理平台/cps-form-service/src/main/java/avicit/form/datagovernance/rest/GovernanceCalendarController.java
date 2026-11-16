package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dto.GovernanceEventCreateRequest;
import avicit.form.datagovernance.service.GovernanceCalendarService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

/**
 * 治理日历控制器
 * 提供治理事件按月查询、即将到期事件查询、事件创建与删除接口
 *
 * @author datagovernance Team
 * @since V3.8.0
 */
@RestController
@RequestMapping("/api/form/governance-calendar")
public class GovernanceCalendarController {

    @Autowired
    private GovernanceCalendarService governanceCalendarService;

    /**
     * 获取指定月份的治理事件
     *
     * @param year  年份
     * @param month 月份
     * @return 该月的事件列表
     */
    @GetMapping("/events")
    public ApiResponse<List<Map<String, Object>>> getEventsByMonth(
            @RequestParam int year,
            @RequestParam int month) {
        List<Map<String, Object>> data = governanceCalendarService.getEventsByMonth(year, month);
        return ApiResponse.success(data);
    }

    /**
     * 获取接下来 N 天内的待执行事件
     *
     * @param days 天数
     * @return 即将到期的事件列表
     */
    @GetMapping("/events/upcoming")
    public ApiResponse<List<Map<String, Object>>> getUpcomingEvents(
            @RequestParam(defaultValue = "7") int days) {
        List<Map<String, Object>> data = governanceCalendarService.getUpcomingEvents(days);
        return ApiResponse.success(data);
    }

    /**
     * 创建治理事件
     *
     * @param request 事件参数 DTO
     * @return 新创建的事件
     */
    @PostMapping("/events")
    public ApiResponse<Map<String, Object>> createEvent(@RequestBody @Valid GovernanceEventCreateRequest request) {
        // 直接调用 Service 的 DTO 重载方法
        Map<String, Object> data = governanceCalendarService.createEvent(request);
        return ApiResponse.success(data);
    }

    /**
     * 删除治理事件
     *
     * @param id 事件 ID
     * @return 操作结果
     */
    @DeleteMapping("/events/{id}")
    public ApiResponse<Object> deleteEvent(@PathVariable Long id) {
        boolean deleted = governanceCalendarService.deleteEvent(id);
        if (deleted) {
            return ApiResponse.success("删除成功");
        }
        return ApiResponse.fail("事件不存在");
    }
}
