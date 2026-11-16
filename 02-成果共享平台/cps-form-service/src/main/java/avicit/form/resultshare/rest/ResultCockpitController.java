package avicit.form.resultshare.rest;

import avicit.form.resultshare.common.ApiResponse;
import avicit.form.resultshare.common.ResultShareException;
import avicit.form.resultshare.dto.ResultCockpitResponse;
import avicit.form.resultshare.service.ResultCockpitExportService;
import avicit.form.resultshare.service.ResultCockpitService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 成果概览 / 成果驾驶舱接口。
 *
 * <p>一次 {@code GET /snapshot} 返回整页数据（全部区块 + 最近更新 + 采集健康），
 * 前端首屏只发一个请求。</p>
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
@RestController
@RequestMapping("/api/form/result-cockpit")
public class ResultCockpitController {

    /** xlsx MIME */
    private static final String XLSX_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    @Autowired
    private ResultCockpitService cockpitService;

    @Autowired
    private ResultCockpitExportService exportService;

    /**
     * 读取整页驾驶舱数据。
     *
     * <p>首次访问会自动生成一次快照，不会返回空白页。</p>
     *
     * @param perspective BUSINESS（默认，业务端）/ ADMIN（管理端，需管理员）
     * @return 整页数据
     */
    @GetMapping("/snapshot")
    public ApiResponse<ResultCockpitResponse> snapshot(
            @RequestParam(value = "perspective", required = false) String perspective) {
        return ApiResponse.success(cockpitService.load(perspective));
    }

    /**
     * 手动刷新快照（管理端「刷新」按钮，仅管理员）。
     *
     * @param perspective 刷新后回读的视角
     * @return 刷新后的整页数据
     */
    @PostMapping("/refresh")
    public ApiResponse<ResultCockpitResponse> refresh(
            @RequestParam(value = "perspective", required = false) String perspective) {
        return ApiResponse.success(cockpitService.refresh(perspective), "快照已刷新");
    }

    /**
     * 导出驾驶舱工作簿（9 个 sheet，用于汇报）。
     *
     * @param perspective BUSINESS（默认）/ ADMIN
     * @param response    直接写出 xlsx 流
     */
    @GetMapping("/export")
    public void export(@RequestParam(value = "perspective", required = false) String perspective,
                       HttpServletResponse response) {
        String stamp = new SimpleDateFormat("yyyyMMdd").format(new Date());
        String name = "成果概览-" + ("ADMIN".equalsIgnoreCase(perspective) ? "管理端-" : "业务端-") + stamp + ".xlsx";
        response.setContentType(XLSX_CONTENT_TYPE);
        try {
            response.setHeader("Content-Disposition",
                    "attachment; filename*=UTF-8''" + URLEncoder.encode(name, "UTF-8"));
            OutputStream out = response.getOutputStream();
            exportService.export(perspective, out);
            out.flush();
        } catch (IOException e) {
            throw new ResultShareException("导出失败: " + e.getMessage());
        }
    }
}
