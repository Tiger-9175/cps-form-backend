package avicit.form.resultshare.service;

import avicit.form.resultshare.common.base.IService;
import avicit.form.resultshare.dto.ResultAttachmentResponse;
import avicit.form.resultshare.entity.ResultAttachment;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 成果附件服务（对应 §3.2 / §7.1 #30–34）。
 *
 * <p>槽位语义：一个 {@code (resultId, fieldKey)} 下可挂多份附件；{@code fieldKey} 即"材料类别"。</p>
 *
 * 已切换平台 OSS 附件体系（前端直连 /api/oss/uploader/*，2026-09-29 弃用保留）。
 *
 * @author resultshare Team
 * @since 2026-09-23
 * @deprecated 已切换平台 OSS 附件体系（前端直连 /api/oss/uploader/*，2026-09-29 弃用保留）
 */
@Deprecated
public interface IResultAttachmentService extends IService<ResultAttachment> {

    /**
     * 上传附件到指定成果的指定材料类别槽位（对应 §7.1 #30）。
     *
     * @param resultId 成果主键
     * @param fieldKey ATTACHMENT 类型字段键（材料类别）
     * @param file     上传文件
     * @return 附件响应
     */
    ResultAttachmentResponse upload(Long resultId, String fieldKey, MultipartFile file);

    /**
     * 按成果列附件（对应 §7.1 #31，仅未删除）。
     *
     * @param resultId 成果主键
     * @return 附件响应列表
     */
    List<ResultAttachmentResponse> listByResult(Long resultId);

    /**
     * 取附件（供下载/预览；不存在或已删除抛 {@code 文件不存在}）。
     *
     * @param id 附件主键
     * @return 附件实体
     */
    ResultAttachment require(Long id);

    /**
     * 软删除附件（对应 §7.1 #34；权限见 §3.2.5：business 仅可删自己上传、admin 放行）。
     *
     * @param id 附件主键
     * @return 是否成功
     */
    boolean delete(Long id);
}
