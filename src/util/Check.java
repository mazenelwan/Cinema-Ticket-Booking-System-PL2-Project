package util;

/** Small input-validation helpers shared by the services. */
public final class Check {
    private Check() { }

    public static void that(boolean condition, String message) {
        if (!condition) {
            throw new ValidationException(message);
        }
    }

    /** Returns the trimmed text, rejecting null or blank input. */
    public static String text(String value, String field) {
        that(value != null && !value.trim().isEmpty(), field + " is required.");
        return value.trim();
    }
}
