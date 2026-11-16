package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.DataPermRequest;
import avicit.form.datagovernance.service.IDataPermRequestService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 数据权限申请 REST API
 * <p>审批不在本项目完成，提供 submit/查询/回写三个核心能力。</p>
 *
 * <p>继承 {@link BaseController}，通过 {@code service} 字段调用业务方法。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-23
 */
@RestController
@RequestMapping("/api/form/data-perm-request")
public class DataPermRequestController extends BaseController<IDataPermRequestService, DataPermRequest> {

    private static final Logger log = LoggerFactory.getLogger(DataPermRequestController.class);

    @Autowired
    private IDataPermRequestService dataPermRequestService;

    /**
     * 注入 Service 并绑定到父类
     */
    @Autowired
    public void configure() {
        setService(this.dataPermRequestService);
    }

    /** 提交权限申请 */
    @PostMapping
    public ApiResponse<DataPermRequest> submit(@RequestBody DataPermRequest request) {
        log.info("收到权限申请: applicant={}, objectType={}", request.getApplicant(), request.getObjectType());
        DataPermRequest saved = service.submit(request);
        return ApiResponse.success(saved, "申请已提交，等待审批");
    }

    /** 根据ID查询 */
    @GetMapping("/{id}")
    public ApiResponse<DataPermRequest> getById(@PathVariable Long id) {
        DataPermRequest req = service.findById(id);
        if (req == null) {
            return ApiResponse.fail("申请记录不存在");
        }
        return ApiResponse.success(req);
    }

    /** 我的申请列表 */
    @GetMapping("/my")
    public ApiResponse<List<DataPermRequest>> myRequests(@RequestParam String applicant) {
        return ApiResponse.success(service.findByApplicant(applicant));
    }

    /** 查询所有申请（管理端） */
    @GetMapping
    public ApiResponse<List<DataPermRequest>> listAll() {
        return ApiResponse.success(service.findAll());
    }

    /**
     * 查询我的权限列表（V3.8.0）
     * <p>返回当前用户拥有权限的所有数据对象，含已审批通过的申请。</p>
     * @param userName 用户名
     * @param pageNum 页码（默认1）
     * @param pageSize 每页条数（默认20）
     * @return 分页权限列表
     */
    @GetMapping("/my-permissions")
    public ApiResponse<PageResult<DataPermRequest>> myPermissions(
            @RequestParam String userName,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        log.info("查询我的权限: userName={}, page={}, size={}", userName, pageNum, pageSize);
        return ApiResponse.success(service.getMyPermissions(userName, pageNum, pageSize));
    }

    /**
     * 外部流程引擎回写审批结果
     * <p>对接公司流程引擎，本项目不提供审批UI。</p>
     */
    @PutMapping("/review/{id}")
    public ApiResponse<Void> reviewResult(@PathVariable Long id,
                                          @RequestParam String status,
                                          @RequestParam(required = false) String reviewer,
                                          @RequestParam(required = false, defaultValue = "") String comment) {
        log.info("审批回写: id={}, status={}, reviewer={}", id, status, reviewer);
        service.reviewResult(id, status, reviewer, comment);
        return ApiResponse.success("审批结果已记录");
    }
}
