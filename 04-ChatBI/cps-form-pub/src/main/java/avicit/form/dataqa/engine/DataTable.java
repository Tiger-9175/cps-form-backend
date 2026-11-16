package avicit.form.dataqa.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 任意 API/SQL/文件结果统一成二维表。 */
public final class DataTable {

    private final String datasetId;
    private final List<ColumnMeta> columns;
    private final List<List<Object>> rows;
    private final String sourceType;

    private DataTable(String datasetId, List<ColumnMeta> columns,
                      List<List<Object>> rows, String sourceType) {
        this.datasetId = datasetId == null ? "" : datasetId;
        this.columns = Collections.unmodifiableList(new ArrayList<>(columns));
        List<List<Object>> copy = new ArrayList<>();
        if (rows != null) {
            for (List<Object> row : rows) {
                copy.add(row == null ? new ArrayList<>() : new ArrayList<>(row));
            }
        }
        this.rows = copy;
        this.sourceType = sourceType == null ? "" : sourceType;
    }

    public static Builder builder(String datasetId) {
        return new Builder(datasetId);
    }

    public static DataTable of(String datasetId, List<ColumnMeta> columns, List<List<Object>> rows) {
        return builder(datasetId).columns(columns).rows(rows).build();
    }

    public DataTable withRows(List<List<Object>> newRows) {
        return new DataTable(datasetId, columns, newRows, sourceType);
    }

    public DataTable withColumns(List<ColumnMeta> newColumns, List<List<Object>> newRows) {
        return new DataTable(datasetId, newColumns, newRows, sourceType);
    }

    public int indexOf(String column) {
        if (column == null) {
            return -1;
        }
        for (int i = 0; i < columns.size(); i++) {
            if (columns.get(i).matches(column)) {
                return i;
            }
        }
        return -1;
    }

    public ColumnMeta column(String name) {
        int i = indexOf(name);
        return i < 0 ? null : columns.get(i);
    }

    public ColumnMeta columnByRole(ColumnRole role) {
        for (ColumnMeta c : columns) {
            if (c.getRole() == role) {
                return c;
            }
        }
        return null;
    }

    public int indexOfRole(ColumnRole role) {
        ColumnMeta c = columnByRole(role);
        return c == null ? -1 : indexOf(c.getName());
    }

    public String getDatasetId() { return datasetId; }
    public List<ColumnMeta> getColumns() { return columns; }
    public List<List<Object>> getRows() { return rows; }
    public String getSourceType() { return sourceType; }
    public int size() { return rows.size(); }

    public static final class Builder {
        private final String datasetId;
        private final List<ColumnMeta> columns = new ArrayList<>();
        private final List<List<Object>> rows = new ArrayList<>();
        private String sourceType = "";

        private Builder(String datasetId) {
            this.datasetId = datasetId;
        }

        public Builder column(ColumnMeta column) {
            if (column != null) {
                columns.add(column);
            }
            return this;
        }

        public Builder columns(List<ColumnMeta> values) {
            if (values != null) {
                for (ColumnMeta c : values) {
                    column(c);
                }
            }
            return this;
        }

        public Builder row(List<Object> row) {
            rows.add(row == null ? new ArrayList<>() : new ArrayList<>(row));
            return this;
        }

        public Builder rows(List<List<Object>> values) {
            if (values != null) {
                for (List<Object> r : values) {
                    row(r);
                }
            }
            return this;
        }

        public Builder sourceType(String value) {
            this.sourceType = value;
            return this;
        }

        public DataTable build() {
            return new DataTable(datasetId, columns, rows, sourceType);
        }
    }
}
