package io.ivyteam.devops.view;

import java.util.Arrays;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.page.ColorScheme;
import com.vaadin.flow.server.VaadinRequest;

/**
 * Remembers the color scheme of a user in a cookie of the browser.
 */
class ColorSchemePreference {

  private static final String COOKIE = "color-scheme";
  private static final int ONE_YEAR = 60 * 60 * 24 * 365;

  static ColorScheme.Value get() {
    var request = VaadinRequest.getCurrent();
    if (request == null || request.getCookies() == null) {
      return ColorScheme.Value.SYSTEM;
    }
    return Arrays.stream(request.getCookies())
        .filter(cookie -> COOKIE.equals(cookie.getName()))
        .map(cookie -> parse(cookie.getValue()))
        .findAny()
        .orElse(ColorScheme.Value.SYSTEM);
  }

  static void set(UI ui, ColorScheme.Value scheme) {
    ui.getPage().setColorScheme(scheme);
    ui.getPage().executeJs("document.cookie = $0",
        COOKIE + "=" + scheme.name() + "; path=/; max-age=" + ONE_YEAR + "; SameSite=Lax");
  }

  private static ColorScheme.Value parse(String value) {
    return switch (value) {
      case "LIGHT" -> ColorScheme.Value.LIGHT;
      case "DARK" -> ColorScheme.Value.DARK;
      default -> ColorScheme.Value.SYSTEM;
    };
  }
}
