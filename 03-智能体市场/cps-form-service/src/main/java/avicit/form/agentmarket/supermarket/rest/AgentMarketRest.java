package avicit.form.agentmarket.supermarket.rest;

import avicit.form.agentmarket.supermarket.dto.AgentCapacityDto;
import avicit.form.agentmarket.supermarket.dto.AgentCardDto;
import avicit.form.agentmarket.supermarket.dto.AgentConfirmRequest;
import avicit.form.agentmarket.supermarket.dto.AgentConfirmResponse;
import avicit.form.agentmarket.supermarket.dto.AgentLaunchRequest;
import avicit.form.agentmarket.supermarket.dto.AgentLaunchResponse;
import avicit.form.agentmarket.supermarket.service.AgentCapacityService;
import avicit.form.agentmarket.supermarket.service.AgentSupermarketService;
import avicit.platform6.core.rest.msg.ResponseMsg;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 智能体超市接口。
 *
 * <p>接口沿用 cps-form 的 CPS 登录拦截器，未登录由平台统一处理。
 * 身份只从服务端上下文取（ThreadContextHelper），不接受前端传登录名。
 * 签发类接口一律 no-store，避免票据进了浏览器缓存或代理缓存。
 *
 * @author cps5-dev
 */
@RestController
@Api(tags = "agentMarket", value = "智能体超市")
@RequestMapping("/api/form/agent-market")
public class AgentMarketRest {

    private final AgentSupermarketService supermarketService;

    private final AgentCapacityService agentCapacityService;

    public AgentMarketRest(
        AgentSupermarketService supermarketService,
        AgentCapacityService agentCapacityService) {
        this.supermarketService = supermarketService;
        this.agentCapacityService = agentCapacityService;
    }

    @GetMapping("/list/v1")
    @ApiOperation(value = "查询智能体目录")
    public ResponseMsg<List<AgentCardDto>> list(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        ResponseMsg<List<AgentCardDto>> msg = new ResponseMsg<>();
        msg.setResponseBody(supermarketService.listCards());
        return msg;
    }

    /**
     * 运行状态：每张卡现在是可用、较忙、已满还是服务异常。
     *
     * <p>只读内存快照，不现场探测，所以再慢也不会拖住页面。前端拿它渲染角标，
     * 让用户点之前就知道结果，而不是进去对着转圈等。
     */
    @GetMapping("/capacity/v1")
    @ApiOperation(value = "查询智能体运行状态与算力占用")
    public ResponseMsg<List<AgentCapacityDto>> capacity(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        ResponseMsg<List<AgentCapacityDto>> msg = new ResponseMsg<>();
        msg.setResponseBody(agentCapacityService.list());
        return msg;
    }

    @PostMapping("/launch/v1")
    @ApiOperation(value = "启动智能体：返回直接打开地址或免密启动地址")
    public ResponseMsg<AgentLaunchResponse> launch(@RequestBody AgentLaunchRequest request,
                                                   HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        ResponseMsg<AgentLaunchResponse> msg = new ResponseMsg<>();
        msg.setResponseBody(supermarketService.launch(request == null ? null : request.getCode()));
        return msg;
    }

    @PostMapping("/confirm/v1")
    @ApiOperation(value = "确认免密启动并签发一次性票据")
    public ResponseMsg<AgentConfirmResponse> confirm(@RequestBody AgentConfirmRequest request,
                                                     HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        ResponseMsg<AgentConfirmResponse> msg = new ResponseMsg<>();
        msg.setResponseBody(supermarketService.confirm(
                request == null ? null : request.getLaunchId(),
                request == null ? null : request.getState(),
                request == null ? null : request.getChallenge()));
        return msg;
    }
}
