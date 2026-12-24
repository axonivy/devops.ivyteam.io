package io.ivyteam.devops.view;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

class TestRelativeTime {

  private static final Instant NOW = Instant.parse("2026-01-01T12:00:00Z");

  @Test
  void format() {
    assertThat(ago(Duration.ofSeconds(-5))).isEqualTo("just now");
    assertThat(ago(Duration.ofSeconds(59))).isEqualTo("just now");
    assertThat(ago(Duration.ofMinutes(1))).isEqualTo("1 minute ago");
    assertThat(ago(Duration.ofHours(23))).isEqualTo("23 hours ago");
    assertThat(ago(Duration.ofDays(1))).isEqualTo("1 day ago");
    assertThat(ago(Duration.ofDays(29))).isEqualTo("29 days ago");
    assertThat(ago(Duration.ofDays(30))).isEqualTo("1 month ago");
    assertThat(ago(Duration.ofDays(364))).isEqualTo("12 months ago");
    assertThat(ago(Duration.ofDays(800))).isEqualTo("2 years ago");
  }

  private static String ago(Duration duration) {
    return RelativeTime.format(NOW.minus(duration), NOW);
  }
}
