package ch.no1hardy.service.shared.helper;

import java.time.LocalDateTime;
import java.time.ZoneId;

public abstract class DateHelper {
    static final ZoneId ZONE = ZoneId.of("CET");

    public static LocalDateTime getCurrentAbsoluteDate() {
        return LocalDateTime.now(ZONE);
    }

    public static boolean isBeforeNow(LocalDateTime date) {
        return date.isBefore(getCurrentAbsoluteDate());
    }

    public static boolean isBetween(LocalDateTime date, LocalDateTime start, LocalDateTime end) {
        return (date.isEqual(start) || date.isAfter(start)) && (date.isEqual(end) || date.isBefore(end));
    }
}
