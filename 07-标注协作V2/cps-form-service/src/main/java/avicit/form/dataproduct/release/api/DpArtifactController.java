package avicit.form.dataproduct.release.api;

import avicit.form.dataproduct.common.api.DpApiResponse;
import avicit.form.dataproduct.release.application.DpArtifactService;
import avicit.form.dataproduct.release.domain.DpArtifact;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 统一产物制品接口：列表与 OSS 下载地址。 */
@RestController
@RequestMapping("/api/form/dp/artifacts")
public class DpArtifactController {

    @Autowired
    private DpArtifactService artifactService;

    @GetMapping
    public DpApiResponse<List<DpArtifact>> list(@RequestParam String bizType,
                                                @RequestParam Long bizId) {
        return DpApiResponse.success(artifactService.list(bizType, bizId));
    }

    @GetMapping("/{id}/download-url")
    public DpApiResponse<Map<String, Object>> downloadUrl(@PathVariable Long id) {
        return DpApiResponse.success(artifactService.downloadInfo(id));
    }
}
