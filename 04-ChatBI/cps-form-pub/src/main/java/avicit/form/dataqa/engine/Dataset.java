package avicit.form.dataqa.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 数据集登记：API/SQL/文件都注册为 Dataset。 */
public final class Dataset {

    public enum SourceType { API, SQL, FILE, OTHER }

    private final String id;
    private final String name;
    private final SourceType sourceType;
    private final List<ColumnMeta> fields;
    private final List<String> synonyms;
    private final String owner;

    private Dataset(String id, String name, SourceType sourceType, List<ColumnMeta> fields,
                    List<String> synonyms, String owner) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("datasetId 不能为空");
        }
        this.id = id.trim();
        this.name = name == null ? id.trim() : name.trim();
        this.sourceType = sourceType == null ? SourceType.OTHER : sourceType;
        this.fields = Collections.unmodifiableList(fields == null
                ? new ArrayList<>() : new ArrayList<>(fields));
        this.synonyms = Collections.unmodifiableList(synonyms == null
                ? new ArrayList<>() : new ArrayList<>(synonyms));
        this.owner = owner == null ? "" : owner.trim();
    }

    public static Builder builder(String id, String name) {
        return new Builder(id, name);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public SourceType getSourceType() { return sourceType; }
    public List<ColumnMeta> getFields() { return fields; }
    public List<String> getSynonyms() { return synonyms; }
    public String getOwner() { return owner; }

    public ColumnMeta field(String nameOrAlias) {
        for (ColumnMeta f : fields) {
            if (f.matches(nameOrAlias)) {
                return f;
            }
        }
        return null;
    }

    public ColumnMeta fieldByRole(ColumnRole role) {
        for (ColumnMeta f : fields) {
            if (f.getRole() == role) {
                return f;
            }
        }
        return null;
    }

    public static final class Builder {
        private final String id;
        private final String name;
        private SourceType sourceType = SourceType.OTHER;
        private final List<ColumnMeta> fields = new ArrayList<>();
        private final List<String> synonyms = new ArrayList<>();
        private String owner = "";

        private Builder(String id, String name) {
            this.id = id;
            this.name = name;
        }

        public Builder sourceType(SourceType value) {
            this.sourceType = value;
            return this;
        }

        public Builder field(ColumnMeta value) {
            if (value != null) {
                fields.add(value);
            }
            return this;
        }

        public Builder fields(List<ColumnMeta> values) {
            if (values != null) {
                for (ColumnMeta f : values) {
                    field(f);
                }
            }
            return this;
        }

        public Builder synonym(String value) {
            if (value != null && !value.trim().isEmpty()) {
                synonyms.add(value.trim());
            }
            return this;
        }

        public Builder owner(String value) {
            this.owner = value;
            return this;
        }

        public Dataset build() {
            return new Dataset(id, name, sourceType, fields, synonyms, owner);
        }
    }
}
