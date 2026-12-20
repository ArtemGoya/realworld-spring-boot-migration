package io.spring;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

public final class InstantFormatter {

  private static final DateTimeFormatter COMMON_INSTANT_FORMATTER =
      DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC);

  private InstantFormatter() {}

  public static String format(Instant instant) {
    return COMMON_INSTANT_FORMATTER.format(instant);
  }
}
