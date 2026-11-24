package avicit.form.chatbi.next.dto;

import java.util.ArrayList;
import java.util.List;

public class GuardResult {

    private boolean valid;
    private List<String> errors = new ArrayList<>();
    private List<String> tables = new ArrayList<>();
    private String sql;

    public boolean isValid() { return valid; }
    public void setValid(boolean valid) { this.valid = valid; }

    public List<String> getErrors() { return errors; }
    public void setErrors(List<String> errors) { this.errors = errors; }

    public List<String> getTables() { return tables; }
    public void setTables(List<String> tables) { this.tables = tables; }

    public String getSql() { return sql; }
    public void setSql(String sql) { this.sql = sql; }
}
