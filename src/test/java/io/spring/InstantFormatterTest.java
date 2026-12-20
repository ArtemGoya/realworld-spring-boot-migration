package io.spring;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class InstantFormatterTest {

  @Test
  void should_format_complete_second_with_three_zeros() {
    Instant wholeSecond = Instant.parse("2026-12-20T19:30:00Z");

    String formatted = InstantFormatter.format(wholeSecond);

    assertEquals("2026-12-20T19:30:00.000Z", formatted);
  }

  @Test
  void should_truncate_microseconds_without_rounding() {
    // 123,999 microseconds (.123999s) -> must truncate to .123, not round to .124
    Instant withMicroseconds = Instant.parse("2026-12-20T19:30:00.123999Z");

    String formatted = InstantFormatter.format(withMicroseconds);

    assertEquals("2026-12-20T19:30:00.123Z", formatted);
  }

  @Test
  void should_format_half_second_with_trailing_zeros() {
    // .5s -> must pad with trailing zeros to .500
    Instant halfSecond = Instant.parse("2026-12-20T19:30:00.5Z");

    String formatted = InstantFormatter.format(halfSecond);

    assertEquals("2026-12-20T19:30:00.500Z", formatted);
  }
}
