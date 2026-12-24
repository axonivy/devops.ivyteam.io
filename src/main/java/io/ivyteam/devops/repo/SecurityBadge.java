package io.ivyteam.devops.repo;

import com.vaadin.flow.component.Component;

import io.ivyteam.devops.securityscanner.SecurityScanner;
import io.ivyteam.devops.view.Ui;

/**
 * Shows the most severe findings of a security scanner, the tooltip contains all
 * of them.
 */
class SecurityBadge {

  static Component create(SecurityScanner scanner) {
    if (scanner == null) {
      return Ui.text("–", "muted");
    }
    var link = Ui.external(scanner.link(), "");
    if (scanner.msg() != null && !scanner.msg().isEmpty()) {
      link.add(Ui.badge("No data", "contrast"));
      link.setTitle(scanner.msg());
      return link;
    }
    if (scanner.critical() > 0) {
      link.add(Ui.badge(scanner.critical() + " critical", "error", "primary"));
    } else if (scanner.high() > 0) {
      link.add(Ui.badge(scanner.high() + " high", "error"));
    } else if (scanner.medium() > 0) {
      link.add(Ui.badge(scanner.medium() + " medium", "warning"));
    } else if (scanner.low() > 0) {
      link.add(Ui.badge(scanner.low() + " low", "contrast"));
    } else {
      link.add(Ui.badge("Clean", "success"));
    }
    link.setTitle("Critical: " + scanner.critical() + " | High: " + scanner.high()
        + " | Medium: " + scanner.medium() + " | Low: " + scanner.low());
    return link;
  }
}
