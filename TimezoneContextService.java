package com.roaster;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

public class TimezoneContextService {

    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy hh:mm a");

    private TimezoneContextService() {
    }

    public static String format(
            LocalDateTime utcDateTime,
            User user
    ) {

        if (utcDateTime == null) {
            return "-";
        }

        ZoneId zone =
                ZoneId.of(user.getTimezone());

        return utcDateTime

                .atZone(ZoneOffset.UTC)

                .withZoneSameInstant(zone)

                .format(DISPLAY_FORMAT);

    }

    public static LocalDateTime convertToUserTime(
            LocalDateTime utcDateTime,
            User user
    ) {

        if (utcDateTime == null) {
            return null;
        }

        return utcDateTime

                .atZone(ZoneOffset.UTC)

                .withZoneSameInstant(
                        ZoneId.of(user.getTimezone())
                )

                .toLocalDateTime();

    }

    public static ZoneId getUserZone(User user) {

        return ZoneId.of(user.getTimezone());

    }

}