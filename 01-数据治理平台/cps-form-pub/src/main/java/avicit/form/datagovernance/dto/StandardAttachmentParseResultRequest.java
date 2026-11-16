package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotNull;

/**
 * 标准文档附件 - 解析结果更新请求 DTO
 *
 * <p>用于 PUT /api/form/standard-attachment/{id}/parse-result 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class StandardAttachmentParseResultRequest {

    /** 解析状态: PENDING/PROCESSING/SUCCESS/FAILED */
    @NotNull
    private String parseStatus;
    /** 解析结果（JSON 字符串） */
    private String parseResult;

    public String getParseStatus() { return parseStatus; }
    public void setParseStatus(String parseStatus) { this.parseStatus = parseStatus; }

    public String getParseResult() { return parseResult; }
    public void setParseResult(String parseResult) { this.parseResult = parseResult; }
}
