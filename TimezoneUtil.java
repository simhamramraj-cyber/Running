package com.roaster;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

public class TimezoneUtil {

    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a z");

    private static final DateTimeFormatter ISO_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");

    private static ZoneId getSafeZoneId(String zoneStr) {
        try {
            if (zoneStr != null && !zoneStr.isBlank()) {
                return ZoneId.of(zoneStr);
            }
        } catch (Exception e) {
            CentralizedLogger.warn(TimezoneUtil.class, "Malformed timezone input: '" + zoneStr + "'. Defaulting to UTC.");
        }
        return ZoneOffset.UTC;
    }

    public static String convertUtcToTimezone(LocalDateTime utcDateTime, String targetTimezone) {
        if (utcDateTime == null) return ""; // FIX: Null-safety check
        ZonedDateTime utcZoned = utcDateTime.atZone(ZoneOffset.UTC);
        ZonedDateTime targetZoned = utcZoned.withZoneSameInstant(getSafeZoneId(targetTimezone));
        return targetZoned.format(DISPLAY_FORMAT);
    }

    public static LocalDateTime convertLocalToUtc(LocalDateTime localDateTime, String sourceTimezone) {
        if (localDateTime == null) return null; // FIX: Null-safety check
        ZonedDateTime localZoned = localDateTime.atZone(getSafeZoneId(sourceTimezone));
        ZonedDateTime utcZoned = localZoned.withZoneSameInstant(ZoneOffset.UTC);
        return utcZoned.toLocalDateTime();
    }

    public static String convertUtcToIso(LocalDateTime utcDateTime, String targetTimezone) {
        if (utcDateTime == null) return ""; // FIX: Null-safety check
        ZonedDateTime utcZoned = utcDateTime.atZone(ZoneOffset.UTC);
        ZonedDateTime targetZoned = utcZoned.withZoneSameInstant(getSafeZoneId(targetTimezone));
        return targetZoned.format(ISO_FORMAT);
    }
}
