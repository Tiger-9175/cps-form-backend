package avicit.form.annotation.rest;

import avicit.form.annotation.common.ApiResponse;
import avicit.form.annotation.service.FileStorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.Map;

/** 通用附件上传：返回可直接访问的 /an-files/... URL。 */
@RestController
@RequestMapping("/api/form/annotation/file")
public class FileController {

    @Autowired
    private FileStorageService fileStorageService;

    @PostMapping("/upload")
    public ApiResponse<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        Map<String, Object> stored = fileStorageService.save(file);
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("url", stored.get("url"));
        result.put("path", stored.get("path"));
        result.put("name", stored.get("name"));
        result.put("size", stored.get("size"));
        result.put("mimeType", stored.get("mimeType"));
        result.put("width", stored.get("width"));
        result.put("height", stored.get("height"));
        return ApiResponse.success(result, "上传成功");
    }
}
