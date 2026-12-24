package io.ivyteam.devops.job;

import java.util.function.Consumer;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.router.Route;

import io.ivyteam.devops.github.GitHubSynchronizer;
import io.ivyteam.devops.github.GitHubSynchronizer.Progress;
import io.ivyteam.devops.view.Ui;
import io.ivyteam.devops.view.View;

@Route("/jobs")
public class JobsView extends View {

  private final GitHubSynchronizer synchronizer;
  private final Button reindexButton;
  private final Span status = Ui.text("", "muted");
  private final ProgressBar progressBar = new ProgressBar();
  private Consumer<Progress> listener;

  public JobsView(GitHubSynchronizer synchronizer) {
    this.synchronizer = synchronizer;

    reindexButton = new Button("Reindex all", VaadinIcon.REFRESH.create());
    reindexButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
    reindexButton.addClickListener(_ -> confirm());

    var page = Ui.page(Ui.card("Reindex all repositories",
        "Loads repositories, branches, pull requests, users and security alerts from GitHub, "
            + "and applies the standard settings to every repository. Runs automatically every night at 00:11.",
        Ui.div("form-actions", reindexButton, status), progressBar));
    page.addClassName("narrow");
    setContent(page);
  }

  @Override
  protected void onAttach(AttachEvent event) {
    super.onAttach(event);
    var ui = event.getUI();
    listener = progress -> ui.access(() -> update(progress));
    synchronizer.addListener(listener);
    update(synchronizer.getProgress());
  }

  @Override
  protected void onDetach(DetachEvent event) {
    synchronizer.removeListener(listener);
    super.onDetach(event);
  }

  private void confirm() {
    var dialog = new ConfirmDialog();
    dialog.setHeader("Reindex all repositories?");
    dialog.setText("This also applies the standard settings to every repository on GitHub, "
        + "and can take several minutes.");
    dialog.setCancelable(true);
    dialog.setConfirmText("Reindex all");
    dialog.addConfirmListener(_ -> start());
    dialog.open();
  }

  private void start() {
    if (synchronizer.isRunning()) {
      return;
    }
    reindexButton.setEnabled(false);
    status.setText("Starting…");
    new Thread(synchronizer::run, "reindex").start();
  }

  private void update(Progress progress) {
    var running = synchronizer.isRunning();
    reindexButton.setEnabled(!running);
    progressBar.setVisible(running);
    if (progress != null) {
      status.setText(progress.message());
      progressBar.setValue(progress.percent());
    }
  }

  @Override
  public String title() {
    return "Jobs";
  }
}
