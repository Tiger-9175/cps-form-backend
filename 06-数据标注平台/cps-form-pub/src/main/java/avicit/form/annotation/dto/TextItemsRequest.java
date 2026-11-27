package avicit.form.annotation.dto;

import java.util.List;

/** 文本样本批量录入请求：contents 每行一条。 */
public class TextItemsRequest {

    private List<String> contents;

    public List<String> getContents() { return contents; }
    public void setContents(List<String> contents) { this.contents = contents; }
}
