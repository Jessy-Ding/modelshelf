package service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Generic load report for persistence operations with non-fatal warnings.
 */
public class LoadReport<T> {

    private final T data;
    private final List<LoadWarning> warnings;

    /**
     * Creates a load report.
     *
     * @param data loaded data payload
     * @param warnings non-fatal warnings
     */
    public LoadReport(T data, List<LoadWarning> warnings) {
        this.data = data;
        this.warnings = List.copyOf(warnings);
    }

    /** @return loaded data payload */
    public T getData() {
        return data;
    }

    /** @return non-fatal warnings emitted during load */
    public List<LoadWarning> getWarnings() {
        return warnings;
    }

    /** @return {@code true} when warnings are present */
    public boolean hasWarnings() {
        return !warnings.isEmpty();
    }

    /**
     * Renders all warnings into a single display string.
     *
     * @return rendered warning text
     */
    public String renderWarnings() {
        return warnings.stream()
                .map(LoadWarning::render)
                .collect(Collectors.joining(" "));
    }
}
