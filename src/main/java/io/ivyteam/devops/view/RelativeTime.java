package io.ivyteam.devops.view;

import java.time.Duration;
import java.time.Instant;

public class RelativeTime {

  public static String format(Instant time, Instant now) {
    var duration = Duration.between(time, now);
    if (duration.toMinutes() < 1) {
      return "just now";
    }
    if (duration.toHours() < 1) {
      return ago(duration.toMinutes(), "minute");
    }
    if (duration.toDays() < 1) {
      return ago(duration.toHours(), "hour");
    }
    var days = duration.toDays();
    if (days < 30) {
      return ago(days, "day");
    }
    if (days < 365) {
      return ago(days / 30, "month");
    }
    return ago(days / 365, "year");
  }

  private static String ago(long amount, String unit) {
    return amount + " " + unit + (amount == 1 ? "" : "s") + " ago";
  }
}
