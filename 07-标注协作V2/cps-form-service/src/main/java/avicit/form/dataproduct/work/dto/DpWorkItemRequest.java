package avicit.form.dataproduct.work.dto;

/** 工作项草稿/提交请求。 */
public class DpWorkItemRequest {

    /** 标注结果 JSON（提交时必填）。 */
    private String resultJson;
    /** 草稿 JSON（保存草稿时使用）。 */
    private String draftJson;

    public String getResultJson() {
        return resultJson;
    }

    public void setResultJson(String resultJson) {
        this.resultJson = resultJson;
    }

    public String getDraftJson() {
        return draftJson;
    }

    public void setDraftJson(String draftJson) {
        this.draftJson = draftJson;
    }
}
