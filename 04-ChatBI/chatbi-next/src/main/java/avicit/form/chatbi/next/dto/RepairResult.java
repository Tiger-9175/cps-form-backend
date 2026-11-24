package avicit.form.chatbi.next.dto;

public class RepairResult {

    private boolean repaired;
    private String sql;
    private String note;

    public boolean isRepaired() { return repaired; }
    public void setRepaired(boolean repaired) { this.repaired = repaired; }

    public String getSql() { return sql; }
    public void setSql(String sql) { this.sql = sql; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
