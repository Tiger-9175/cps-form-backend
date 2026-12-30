package avicit.form.dataproduct.release.application;

import avicit.form.dataproduct.common.context.DpRequestContext;
import avicit.form.dataproduct.common.exception.DpBizException;
import avicit.form.dataproduct.common.storage.DpOssStorageService;
import avicit.form.dataproduct.governance.dao.DpGovernanceDao;
import avicit.form.dataproduct.release.dao.DpArtifactDao;
import avicit.form.dataproduct.release.domain.DpArtifact;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 统一产物制品服务：所有生成文件先上传平台 OSS，再登记 DP_ARTIFACT；下载统一返回 OSS 下载地址。
 */
@DS("lcqd")
@Service("dpArtifactService")
public class DpArtifactService {

    @Autowired
    private DpArtifactDao artifactDao;

    @Autowired
    private DpOssStorageService ossStorageService;

    @Autowired
    private DpGovernanceDao governanceDao;

    public List<DpArtifact> list(String bizType, Long bizId) {
        if (isBlank(bizType) || bizId == null) {
            return new java.util.ArrayList<DpArtifact>();
        }
        return artifactDao.selectArtifacts(bizType.trim().toUpperCase(), bizId);
    }

    public DpArtifact require(Long id) {
        DpArtifact artifact = artifactDao.selectArtifactById(id);
        if (artifact == null) {
            throw new DpBizException("DP-404-060", "制品不存在");
        }
        return artifact;
    }

    /**
     * 下载地址：统一走平台 OSS download/v1/{fileId}；历史无 fileId 的地址按原地址兜底。
     */
    public Map<String, Object> downloadInfo(Long id) {
        DpArtifact artifact = require(id);
        String url;
        if (!isBlank(artifact.getFileId())) {
            url = "/api/oss/uploader/download/v1/" + artifact.getFileId();
        } else {
            url = artifact.getFilePath();
        }
        if (isBlank(url)) {
            throw new DpBizException("DP-404-061", "制品文件地址为空");
        }
        governanceDao.insertAudit("ARTIFACT", "DOWNLOAD", artifact.getBizType(),
                String.valueOf(artifact.getBizId()), artifact.getFileName(),
                DpRequestContext.currentUserId(), DpRequestContext.currentUserName(), null);
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("id", artifact.getId());
        result.put("fileName", artifact.getFileName());
        result.put("fileSize", artifact.getFileSize());
        result.put("checksum", artifact.getChecksum());
        result.put("downloadUrl", url);
        return result;
    }

    public void clearArtifacts(String bizType, Long bizId) {
        List<DpArtifact> existing = artifactDao.selectArtifacts(bizType, bizId);
        artifactDao.deleteArtifacts(bizType, bizId);
        removeOssFiles(existing);
    }

    public void clearArtifactsByType(String bizType, Long bizId, String artifactType) {
        List<DpArtifact> existing = artifactDao.selectArtifacts(bizType, bizId);
        artifactDao.deleteArtifactsByType(bizType, bizId, artifactType);
        List<DpArtifact> target = new java.util.ArrayList<DpArtifact>();
        if (existing != null) {
            for (DpArtifact artifact : existing) {
                if (artifactType.equals(artifact.getArtifactType())) {
                    target.add(artifact);
                }
            }
        }
        removeOssFiles(target);
    }

    private void removeOssFiles(List<DpArtifact> artifacts) {
        if (artifacts == null) {
            return;
        }
        for (DpArtifact artifact : artifacts) {
            if (!isBlank(artifact.getFileId())) {
                ossStorageService.delete(artifact.getFileId());
            }
        }
    }

    /**
     * 上传文件到平台 OSS 并登记制品。
     */
    @Transactional(rollbackFor = Exception.class)
    public DpArtifact saveArtifact(String bizType, Long bizId, String artifactType,
                                   String tableName, String elementId,
                                   String fileName, byte[] bytes) {
        DpOssStorageService.UploadResult uploaded =
                ossStorageService.upload(tableName, String.valueOf(bizId), elementId, fileName, bytes);
        DpArtifact artifact = new DpArtifact();
        artifact.setBizType(bizType);
        artifact.setBizId(bizId);
        artifact.setArtifactType(artifactType);
        artifact.setFileId(uploaded.getFileId());
        artifact.setFileName(uploaded.getFileName());
        artifact.setFilePath(uploaded.getFilePath());
        artifact.setFileSize(uploaded.getFileSize());
        artifact.setChecksum(uploaded.getChecksum());
        artifact.setStatus("READY");
        artifact.setMessage("生成成功");
        artifact.setCreateBy(DpRequestContext.currentUserId());
        artifactDao.insertArtifact(artifact);
        return artifact;
    }

    public DpArtifact saveTextArtifact(String bizType, Long bizId, String artifactType,
                                       String tableName, String elementId,
                                       String fileName, String text) {
        byte[] bytes = (text == null ? "" : text).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return saveArtifact(bizType, bizId, artifactType, tableName, elementId, fileName, bytes);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
