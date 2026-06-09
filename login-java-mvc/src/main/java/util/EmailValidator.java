package util;

public final class EmailValidator {

    private EmailValidator() {}

    public static boolean isValid(String value) {
        if (value == null || !value.contains("@")) return false;
        int at = value.indexOf('@');
        String local = value.substring(0, at).strip();
        String domain = value.substring(at + 1).strip();
        if (local.isEmpty() || domain.isEmpty()) return false;
        return domain.contains(".");
    }
}
