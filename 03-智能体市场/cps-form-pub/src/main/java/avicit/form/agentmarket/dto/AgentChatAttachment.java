package avicit.form.agentmarket.dto;

/**
 * 对话附件（已上传到 Dify 的文件引用）。
 *
 * <p>附件不经过平台落盘：前端先调用
 * {@code POST /api/form/agent-chat/files/upload} 由后端即时转发到 Dify
 * {@code /files/upload}，拿到 {@code upload_file_id} 后再随提问提交。
 * 后端在组装 Dify 请求时按文件名推断文件类型（document/image/audio/video）。</p>
 *
 * @author agentmarket Team
 * @since 2026-12-03
 */
public class AgentChatAttachment {

    /** Dify 返回的文件 ID（files[].upload_file_id） */
    private String uploadFileId;

    /** 原始文件名（用于类型推断与历史回放展示） */
    private String fileName;

    public String getUploadFileId() { return uploadFileId; }
    public void setUploadFileId(String uploadFileId) { this.uploadFileId = uploadFileId; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
}
