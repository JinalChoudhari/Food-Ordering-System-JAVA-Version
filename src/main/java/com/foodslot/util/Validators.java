package com.foodslot.util;

import java.util.regex.Pattern;

/** Port of includes/validators.php. */
public final class Validators {

    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+'-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^[6-9]\\d{9}$");

    private Validators() { }

    public static boolean isNonEmpty(String value) {
        return value != null && !value.trim().isEmpty();
    }

    public static boolean isEmail(String value) {
        return value != null && EMAIL.matcher(value.trim()).matches();
    }

    /** 10-digit Indian mobile number; spaces are ignored. */
    public static boolean isPhone(String value) {
        return value != null && PHONE.matcher(value.replaceAll("\\s+", "")).matches();
    }

    public static boolean isStrongPassword(String value) {
        return value != null && value.length() >= 6;
    }

    /** Escapes LIKE wildcards using '!' as the escape character. */
    public static String escapeLike(String value) {
        return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    public static String trimToNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}
