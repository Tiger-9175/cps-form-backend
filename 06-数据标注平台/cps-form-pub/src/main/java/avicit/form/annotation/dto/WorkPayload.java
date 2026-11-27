package avicit.form.annotation.dto;

/** 草稿/提交载荷：标注结果统一以 JSON 字符串传输。 */
public class WorkPayload {

    private String draftJson;
    private String resultJson;

    public String getDraftJson() { return draftJson; }
    public void setDraftJson(String draftJson) { this.draftJson = draftJson; }

    public String getResultJson() { return resultJson; }
    public void setResultJson(String resultJson) { this.resultJson = resultJson; }
}
