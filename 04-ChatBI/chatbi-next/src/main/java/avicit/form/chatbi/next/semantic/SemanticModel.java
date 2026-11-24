package avicit.form.chatbi.next.semantic;

import java.util.ArrayList;
import java.util.List;

public class SemanticModel {

    private String version = "v1";
    private List<SemanticDataset> datasets = new ArrayList<>();
    private List<SemanticRelation> relations = new ArrayList<>();

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public List<SemanticDataset> getDatasets() { return datasets; }
    public void setDatasets(List<SemanticDataset> datasets) { this.datasets = datasets; }

    public List<SemanticRelation> getRelations() { return relations; }
    public void setRelations(List<SemanticRelation> relations) { this.relations = relations; }

    public SemanticDataset dataset(String code) {
        for (SemanticDataset dataset : datasets) {
            if (dataset.getCode() != null && dataset.getCode().equalsIgnoreCase(code)) {
                return dataset;
            }
        }
        return null;
    }
}
