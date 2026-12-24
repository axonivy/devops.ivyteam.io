package io.ivyteam.devops.repo;

import org.springframework.beans.factory.annotation.Autowired;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.WildcardParameter;

import io.ivyteam.devops.branch.BranchGrid;
import io.ivyteam.devops.branch.BranchRepository;
import io.ivyteam.devops.file.FileCache;
import io.ivyteam.devops.file.FileRepository;
import io.ivyteam.devops.github.GitHubProvider;
import io.ivyteam.devops.github.GitHubRepoConfigurator;
import io.ivyteam.devops.github.GitHubSynchronizer;
import io.ivyteam.devops.pullrequest.PullRequestCache;
import io.ivyteam.devops.pullrequest.PullRequestGrid;
import io.ivyteam.devops.pullrequest.PullRequestRepository;
import io.ivyteam.devops.repo.check.RepoCheck;
import io.ivyteam.devops.repo.codeowner.CodeOwners;
import io.ivyteam.devops.securityscanner.ScanType;
import io.ivyteam.devops.securityscanner.SecurityScannerRepository;
import io.ivyteam.devops.securityscanner.SecurityScannerRepository.Key;
import io.ivyteam.devops.user.UserCache;
import io.ivyteam.devops.user.UserRepository;
import io.ivyteam.devops.view.BackgroundTask;
import io.ivyteam.devops.view.Ui;
import io.ivyteam.devops.view.UrlState;
import io.ivyteam.devops.view.UrlTabs;
import io.ivyteam.devops.view.View;

@Route("/repository")
public class RepoView extends View implements HasUrlParameter<String> {

  @Autowired
  private GitHubProvider gitHub;

  @Autowired
  private RepoRepository repos;

  @Autowired
  private BranchRepository branches;

  @Autowired
  private FileRepository files;

  @Autowired
  private PullRequestRepository pullRequests;

  @Autowired
  private UserRepository users;

  @Autowired
  private SecurityScannerRepository securityScanners;

  @Autowired
  private GitHubSynchronizer synchronizer;

  @Override
  public void setParameter(BeforeEvent event, @WildcardParameter String parameter) {
    title.setText(parameter);
    highlightRepositoriesFor(event.getLocation().getPath());

    var repo = repos.all().stream()
        .filter(r -> r.name().equals(parameter))
        .findAny()
        .orElse(null);
    if (repo == null) {
      setTitleExtras();
      setActions();
      setContent(Ui.emptyState(VaadinIcon.DATABASE, "Repository not found",
          "It may be archived, renamed or not indexed yet."));
      return;
    }

    setTitleExtras(Ui.gitHubLink(repo.gitHubLink()));
    setActions(reindexButton(repo), updateSettingsButton(repo));

    var url = new UrlState(event.getLocation());
    var userCache = new UserCache(users.all());
    var repoPrs = pullRequests.findByRepository(repo.name());
    var repoBranches = branches.findByRepo(repo.name());

    var tabs = new UrlTabs(url);
    tabs.addTab("overview", "Overview", createOverview(repo, userCache));
    tabs.addTab("pulls", "Pull Requests", repoPrs.size(),
        new PullRequestGrid(repoPrs, userCache, url).withoutRepository().create());
    tabs.addTab("branches", "Branches", repoBranches.size(),
        new BranchGrid(repoBranches, new PullRequestCache(repoPrs), userCache, url).withoutRepository().create());
    setContent(tabs.restoreSelection());
  }

  private Component createOverview(Repo repo, UserCache userCache) {
    return Ui.div("cards", createCodeOwners(repo, userCache), createChecks(repo), createSecurity(repo),
        createFiles(repo), createSettings(repo));
  }

  private Component createCodeOwners(Repo repo, UserCache userCache) {
    var owners = CodeOwners.mainOwners(repo, new FileCache(files.all(repo)));
    return Ui.card("Code owners", "", Ui.owners(owners, userCache));
  }

  private Component createChecks(Repo repo) {
    var card = Ui.card("Checks", "");
    for (var result : RepoCheck.run(repo, new FileCache(files.all(repo)))) {
      var icon = (result.success() ? VaadinIcon.CHECK_CIRCLE : VaadinIcon.CLOSE_CIRCLE).create();
      icon.setTooltipText(result.success() ? "Passed" : "Failed");
      var row = Ui.div("check", icon, new Span(result.message()));
      row.addClassName(result.success() ? "success" : "failed");
      card.add(row);
    }
    return card;
  }

  private Component createSecurity(Repo repo) {
    var scanners = securityScanners.all();
    return Ui.card("Security alerts", "",
        row("Dependabot", SecurityBadge.create(scanners.get(new Key(repo.name(), ScanType.DEPENDABOT)))),
        row("Code scanning", SecurityBadge.create(scanners.get(new Key(repo.name(), ScanType.CODE_SCANNING)))),
        row("Secret scanning", SecurityBadge.create(scanners.get(new Key(repo.name(), ScanType.SECRET_SCANNING)))));
  }

  private Component createSettings(Repo repo) {
    var card = Ui.card("GitHub settings", "",
        row("Visibility", new Span(repo.privateRepo() ? "Private" : "Public")),
        row("Archived", yesNo(repo.archived())),
        row("Fork", yesNo(repo.fork())),
        row("Vulnerability alerts", onOff(repo.isVulnAlertOn())),
        row("Delete branch on merge", onOff(repo.deleteBranchOnMerge())),
        row("Issues", onOff(repo.issues())),
        row("Projects", onOff(repo.projects())),
        row("Wiki", onOff(repo.wiki())),
        row("Webhooks", yesNo(repo.hooks())));
    var hasAutolinks = repo.autolinks() != null && !repo.autolinks().isBlank();
    card.add(row("Autolinks", hasAutolinks ? new Span("") : Ui.text("None", "muted")));
    if (hasAutolinks) {
      var autolinks = new Pre(repo.autolinks());
      autolinks.addClassName("autolinks");
      card.add(autolinks);
    }
    return card;
  }

  private Component createFiles(Repo repo) {
    var card = Ui.card("Files", "");
    var repoFiles = files.all(repo);
    if (repoFiles.isEmpty()) {
      card.add(Ui.text("No indexed files", "muted"));
    }
    for (var file : repoFiles) {
      var content = new Pre(file.content() == null ? "" : file.content());
      content.addClassName("file-content");
      var details = new Details(file.path(), content);
      details.addClassName("file");
      card.add(details);
    }
    return card;
  }

  private static Component row(String label, Component value) {
    return Ui.div("row", new Span(label), value);
  }

  private static Component yesNo(boolean value) {
    return value ? new Span("Yes") : Ui.text("No", "muted");
  }

  private static Component onOff(boolean value) {
    return value ? new Span("On") : Ui.text("Off", "muted");
  }

  private Button reindexButton(Repo repo) {
    var button = actionButton("Reindex", VaadinIcon.REFRESH);
    button.setTooltipText("Load the latest data of this repository from GitHub");
    button.addClickListener(_ -> BackgroundTask.run(button, repo.name() + " is up to date",
        () -> synchronizer.synch(repo)));
    return button;
  }

  private Button updateSettingsButton(Repo repo) {
    var button = actionButton("Update settings", VaadinIcon.COG);
    button.setTooltipText("Apply the standard settings to this repository on GitHub");
    button.addClickListener(_ -> {
      var dialog = new ConfirmDialog();
      dialog.setHeader("Update settings on GitHub?");
      dialog.setText("This changes " + repo.name() + " on GitHub: delete branch on merge and issues are turned on, "
          + "projects and wiki are turned off, and autolinks and branch protection are set as configured "
          + "in the settings.");
      dialog.setCancelable(true);
      dialog.setConfirmText("Update settings");
      dialog.addConfirmListener(_ -> BackgroundTask.run(button, "Settings of " + repo.name() + " are updated", () -> {
        new GitHubRepoConfigurator(gitHub, branches, repo).run();
        synchronizer.synch(repo);
      }));
      dialog.open();
    });
    return button;
  }

  private static Button actionButton(String label, VaadinIcon icon) {
    var button = new Button(Ui.div("link-cell", icon.create(), Ui.text(label, "label")));
    button.setAriaLabel(label);
    button.addThemeVariants(ButtonVariant.LUMO_SMALL);
    return button;
  }
}
