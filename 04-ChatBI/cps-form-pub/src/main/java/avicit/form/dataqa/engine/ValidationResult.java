package avicit.form.dataqa.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 算子/计划校验结果。 */
public final class ValidationResult {

    private final boolean valid;
    private final List<String> errors;

    private ValidationResult(boolean valid, List<String> errors) {
        this.valid = valid;
        this.errors = Collections.unmodifiableList(errors == null
                ? new ArrayList<>() : new ArrayList<>(errors));
    }

    public static ValidationResult ok() {
        return new ValidationResult(true, null);
    }

    public static ValidationResult fail(String... errors) {
        List<String> list = new ArrayList<>();
        if (errors != null) {
            Collections.addAll(list, errors);
        }
        return new ValidationResult(false, list);
    }

    public boolean isValid() { return valid; }
    public List<String> getErrors() { return errors; }

    public String message() {
        return errors.isEmpty() ? "" : String.join("；", errors);
    }
}
