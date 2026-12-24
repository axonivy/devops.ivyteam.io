package io.ivyteam.devops.view;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.UIDetachedException;
import com.vaadin.flow.component.button.Button;

/**
 * Runs long running work without blocking the UI. The button is disabled
 * meanwhile, and the current page is refreshed when the work is done.
 */
public class BackgroundTask {

  private static final Logger LOGGER = LoggerFactory.getLogger(BackgroundTask.class);

  public static void run(Button button, String successMessage, Runnable work) {
    var ui = button.getUI().orElseGet(UI::getCurrent);
    button.setEnabled(false);
    Thread.ofVirtual().start(() -> {
      try {
        work.run();
        access(ui, () -> {
          Ui.success(successMessage);
          if (button.isAttached()) {
            ui.refreshCurrentRoute(false);
          }
        });
      } catch (Exception ex) {
        LOGGER.error("Background task failed", ex);
        access(ui, () -> {
          button.setEnabled(true);
          Ui.error("Failed: " + ex.getMessage());
        });
      }
    });
  }

  private static void access(UI ui, Runnable update) {
    try {
      ui.access(update::run);
    } catch (UIDetachedException ex) {
      LOGGER.debug("Browser was closed before the task has finished");
    }
  }
}
