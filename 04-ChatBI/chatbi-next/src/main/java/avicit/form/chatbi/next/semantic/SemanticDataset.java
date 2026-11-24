package avicit.form.chatbi.next.semantic;

import java.util.ArrayList;
import java.util.List;

public class SemanticDataset {

    private String code;
    private String name;
    private String domain;
    private String schema;
    private String table;
    private String description;
    private List<String> keywords = new ArrayList<>();
    private List<String> defaultColumns = new ArrayList<>();
    private List<SemanticColumn> columns = new ArrayList<>();

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDomain() { return domain; }
    public void setDomain(String domain) { this.domain = domain; }

    public String getSchema() { return schema; }
    public void setSchema(String schema) { this.schema = schema; }

    public String getTable() { return table; }
    public void setTable(String table) { this.table = table; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public List<String> getKeywords() { return keywords; }
    public void setKeywords(List<String> keywords) { this.keywords = keywords; }

    public List<String> getDefaultColumns() { return defaultColumns; }
    public void setDefaultColumns(List<String> defaultColumns) { this.defaultColumns = defaultColumns; }

    public List<SemanticColumn> getColumns() { return columns; }
    public void setColumns(List<SemanticColumn> columns) { this.columns = columns; }

    public SemanticColumn column(String name) {
        for (SemanticColumn column : columns) {
            if (column.getName() != null && column.getName().equalsIgnoreCase(name)) {
                return column;
            }
        }
        return null;
    }

    public String qualifiedTable() {
        return (schema == null || schema.trim().isEmpty() ? "" : schema + ".") + table;
    }
}
