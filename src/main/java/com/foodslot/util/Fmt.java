package com.foodslot.util;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.stereotype.Component;

/** Template formatting helpers, used in Thymeleaf as ${@fmt.time(x)} - matches the PHP date()/number_format() output. */
@Component("fmt")
public class Fmt {

    private static final Locale EN = Locale.ENGLISH;
    private static final DateTimeFormatter DAY_MONTH_SHORT = DateTimeFormatter.ofPattern("EEE, dd MMM", EN);      // D, d M
    private static final DateTimeFormatter DAY_MONTH_YEAR = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", EN);  // D, d M Y
    private static final DateTimeFormatter DATE_MEDIUM = DateTimeFormatter.ofPattern("dd MMM yyyy", EN);          // d M Y
    private static final DateTimeFormatter DATE_SHORT = DateTimeFormatter.ofPattern("dd MMM", EN);                // d M
    private static final DateTimeFormatter WEEKDAY_SHORT = DateTimeFormatter.ofPattern("EEE dd MMM", EN);         // D d M
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", EN);                     // g:i A
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM, h:mm a", EN);         // d M, g:i A

    public String dayShort(LocalDate d) { return d == null ? "" : d.format(DAY_MONTH_SHORT); }
    public String dayLong(LocalDate d) { return d == null ? "" : d.format(DAY_MONTH_YEAR); }
    public String date(LocalDate d) { return d == null ? "" : d.format(DATE_MEDIUM); }
    public String dateShort(LocalDate d) { return d == null ? "" : d.format(DATE_SHORT); }
    public String weekday(LocalDate d) { return d == null ? "" : d.format(WEEKDAY_SHORT); }
    public String time(LocalTime t) { return t == null ? "" : t.format(TIME); }
    public String dateTime(LocalDateTime t) { return t == null ? "" : t.format(DATE_TIME); }
    public String date(LocalDateTime t) { return t == null ? "" : t.format(DATE_MEDIUM); }
    public String time(LocalDateTime t) { return t == null ? "" : t.format(TIME); }

    /** "12:00 PM – 1:00 PM" */
    public String range(LocalTime start, LocalTime end) { return time(start) + " – " + time(end); }

    /** ₹1,234.50 */
    public String money(BigDecimal v) { return "₹" + format(v, "#,##0.00"); }

    /** ₹1,235 (no decimals) */
    public String money0(BigDecimal v) { return "₹" + format(v, "#,##0"); }

    public String plain(BigDecimal v) { return format(v, "0.00"); }

    private String format(BigDecimal v, String pattern) {
        BigDecimal value = v == null ? BigDecimal.ZERO : v;
        return new DecimalFormat(pattern, DecimalFormatSymbols.getInstance(EN)).format(value);
    }

    /** Value for <input type="date"> */
    public String iso(LocalDate d) { return d == null ? "" : d.toString(); }

    public String plural(long n, String singular, String plural) { return n == 1 ? singular : plural; }
}
