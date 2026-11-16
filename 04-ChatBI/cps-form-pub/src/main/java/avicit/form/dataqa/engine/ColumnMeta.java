package avicit.form.dataqa.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 通用列元数据。 */
public final class ColumnMeta {

    private final String name;
    private final ColumnType type;
    private final ColumnRole role;
    private final List<String> aliases;
    private final String unit;

    private ColumnMeta(String name, ColumnType type, ColumnRole role,
                       List<String> aliases, String unit) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("列名不能为空");
        }
        this.name = name.trim();
        this.type = type == null ? ColumnType.UNKNOWN : type;
        this.role = role == null ? ColumnRole.UNKNOWN : role;
        this.aliases = aliases == null ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(aliases));
        this.unit = unit == null ? "" : unit.trim();
    }

    public static ColumnMeta of(String name, ColumnType type, ColumnRole role) {
        return new ColumnMeta(name, type, role, null, null);
    }

    public static ColumnMeta of(String name, ColumnType type) {
        return new ColumnMeta(name, type, ColumnRole.UNKNOWN, null, null);
    }

    public static ColumnMeta string(String name) {
        return of(name, ColumnType.STRING, ColumnRole.UNKNOWN);
    }

    public static ColumnMeta number(String name) {
        return of(name, ColumnType.NUMBER, ColumnRole.UNKNOWN);
    }

    public ColumnMeta withRole(ColumnRole newRole) {
        return new ColumnMeta(name, type, newRole, aliases, unit);
    }

    public ColumnMeta withAliases(String... values) {
        List<String> list = new ArrayList<>();
        if (values != null) {
            for (String v : values) {
                if (v != null && !v.trim().isEmpty()) {
                    list.add(v.trim());
                }
            }
        }
        return new ColumnMeta(name, type, role, list, unit);
    }

    public ColumnMeta withUnit(String newUnit) {
        return new ColumnMeta(name, type, role, aliases, newUnit);
    }

    public String getName() { return name; }
    public ColumnType getType() { return type; }
    public ColumnRole getRole() { return role; }
    public List<String> getAliases() { return aliases; }
    public String getUnit() { return unit; }

    public boolean matches(String text) {
        if (text == null) {
            return false;
        }
        String t = text.trim();
        if (name.equalsIgnoreCase(t)) {
            return true;
        }
        for (String alias : aliases) {
            if (alias.equalsIgnoreCase(t)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String toString() {
        return name + "(" + type + "," + role + ")";
    }
}
