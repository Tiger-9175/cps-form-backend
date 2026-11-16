package avicit.form.dataqa.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 通用查询计划：数据集 + 有序算子步骤。 */
public final class QueryPlan {

    private final String datasetId;
    private final List<PlanStep> steps;
    private final String version;

    private QueryPlan(String datasetId, List<PlanStep> steps, String version) {
        this.datasetId = datasetId == null ? "" : datasetId;
        this.steps = Collections.unmodifiableList(steps == null
                ? new ArrayList<>() : new ArrayList<>(steps));
        this.version = version == null ? "v1" : version;
    }

    public static Builder builder(String datasetId) {
        return new Builder(datasetId);
    }

    public static QueryPlan of(String datasetId, PlanStep... steps) {
        Builder b = builder(datasetId);
        if (steps != null) {
            for (PlanStep s : steps) {
                b.step(s);
            }
        }
        return b.build();
    }

    public String getDatasetId() { return datasetId; }
    public List<PlanStep> getSteps() { return steps; }
    public String getVersion() { return version; }

    public static final class Builder {
        private final String datasetId;
        private final List<PlanStep> steps = new ArrayList<>();
        private String version = "v1";

        private Builder(String datasetId) {
            this.datasetId = datasetId;
        }

        public Builder step(PlanStep step) {
            if (step != null) {
                steps.add(step);
            }
            return this;
        }

        public Builder version(String value) {
            this.version = value;
            return this;
        }

        public QueryPlan build() {
            return new QueryPlan(datasetId, steps, version);
        }
    }
}
