package io.ivyteam.devops.repo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;

import io.ivyteam.devops.branch.BranchRepository;
import io.ivyteam.devops.file.FileCache;
import io.ivyteam.devops.file.FileRepository;
import io.ivyteam.devops.pullrequest.PullRequestRepository;
import io.ivyteam.devops.repo.check.RepoCheck;
import io.ivyteam.devops.repo.check.RepoCheck.Result;
import io.ivyteam.devops.repo.codeowner.CodeOwners;
import io.ivyteam.devops.securityscanner.ScanType;
import io.ivyteam.devops.securityscanner.SecurityScanner;
import io.ivyteam.devops.securityscanner.SecurityScannerRepository;
import io.ivyteam.devops.securityscanner.SecurityScannerRepository.Key;
import io.ivyteam.devops.user.UserCache;
import io.ivyteam.devops.user.UserRepository;
import io.ivyteam.devops.view.Ui;
import io.ivyteam.devops.view.UrlState;
import io.ivyteam.devops.view.View;

@Route("")
public class ReposView extends View implements BeforeEnterObserver {

  private static final String SEARCH_KEY = "search";
  private static final String SHOW_KEY = "show";

  private final RepoRepository repos;
  private final PullRequestRepository prs;
  private final BranchRepository branches;
  private final FileRepository files;
  private final SecurityScannerRepository securityScanners;
  private final UserRepository users;

  private List<Repo> repositories;
  private Map<String, Long> prCount;
  private Map<Key, SecurityScanner> scanners;
  private Map<String, List<Result>> failedChecks;
  private Map<String, List<String>> codeOwners;
  private Show show;

  public ReposView(RepoRepository repos, PullRequestRepository prs, BranchRepository branches, FileRepository files,
      SecurityScannerRepository securityScanners, UserRepository users) {
    this.repos = repos;
    this.prs = prs;
    this.branches = branches;
    this.files = files;
    this.securityScanners = securityScanners;
    this.users = users;
  }

  @Override
  public void beforeEnter(BeforeEnterEvent event) {
    repositories = repos.all();
    prCount = prs.countByRepo();
    scanners = securityScanners.all();
    var fileCache = new FileCache(files.all());
    failedChecks = failedChecks(fileCache);
    codeOwners = repositories.stream()
        .collect(Collectors.toMap(Repo::name, repo -> CodeOwners.mainOwners(repo, fileCache)));

    var url = new UrlState(event.getLocation());
    show = Show.of(url.get(SHOW_KEY, Show.ALL.key));

    var grid = createGrid();
    var search = Ui.search("Search repositories", url.get(SEARCH_KEY, ""));
    var count = Ui.text("", "result-count");

    var dataView = grid.getListDataView();
    dataView.addFilter(repo -> repo.name().toLowerCase().contains(search.getValue().trim().toLowerCase()));
    dataView.addFilter(repo -> filter(show).test(repo));

    Runnable refresh = () -> {
      dataView.refreshAll();
      count.setText(Ui.count(dataView.getItemCount(), repositories.size(), "repositories"));
    };
    search.addValueChangeListener(e -> {
      url.set(SEARCH_KEY, e.getValue(), "");
      refresh.run();
    });
    refresh.run();

    var tiles = createTiles(() -> {
      url.set(SHOW_KEY, show.key, Show.ALL.key);
      refresh.run();
    });
    setContent(Ui.page(tiles, Ui.toolbar(search, count), grid));
  }

  private Map<String, List<Result>> failedChecks(FileCache fileCache) {
    var failed = new HashMap<String, List<Result>>();
    for (var repo : repositories) {
      failed.put(repo.name(), RepoCheck.run(repo, fileCache).stream()
          .filter(result -> !result.success())
          .toList());
    }
    return failed;
  }

  private Component createTiles(Runnable onChange) {
    var buttons = new ArrayList<NativeButton>();
    for (var filter : Show.values()) {
      var amount = repositories.stream().filter(filter(filter)).count();
      var button = new NativeButton();
      button.add(Ui.text(String.valueOf(amount), "tile-value"), Ui.text(filter.label, "tile-label"));
      button.addClassName("tile");
      button.getElement().setAttribute("aria-pressed", String.valueOf(filter == show));
      button.addClickListener(_ -> {
        // a second click on the active filter removes it again
        show = filter == show ? Show.ALL : filter;
        for (var other : Show.values()) {
          buttons.get(other.ordinal()).getElement().setAttribute("aria-pressed", String.valueOf(other == show));
        }
        onChange.run();
      });
      buttons.add(button);
    }
    return Ui.div("tiles", buttons.toArray(Component[]::new));
  }

  private Predicate<Repo> filter(Show filter) {
    return switch (filter) {
      case ALL -> _ -> true;
      case ALERTS -> this::hasSevereAlerts;
      case FAILING -> repo -> !failedChecks.get(repo.name()).isEmpty();
      case PULLS -> repo -> prCount.getOrDefault(repo.name(), 0L) > 0;
    };
  }

  private boolean hasSevereAlerts(Repo repo) {
    for (var type : ScanType.values()) {
      var scanner = scanners.get(new Key(repo.name(), type));
      if (scanner != null && scanner.critical() + scanner.high() > 0) {
        return true;
      }
    }
    return false;
  }

  private Grid<Repo> createGrid() {
    var grid = new Grid<Repo>(repositories);
    Ui.style(grid, "No repositories found");

    grid.addComponentColumn(ReposView::nameCell)
        .setHeader("Name")
        .setWidth("280px")
        .setFlexGrow(1)
        .setSortable(true)
        .setComparator(Comparator.comparing(Repo::name));

    var userCache = new UserCache(users.all());
    grid.addComponentColumn(repo -> Ui.owners(codeOwners.get(repo.name()), userCache))
        .setHeader("Code owners")
        .setWidth("140px")
        .setFlexGrow(0)
        .setSortable(true)
        .setComparator(Comparator.comparing(repo -> String.join(",", codeOwners.get(repo.name())),
            String.CASE_INSENSITIVE_ORDER));

    var branchCount = branches.countByRepo();
    addCountColumn(grid, "PRs", "pulls", prCount);
    addCountColumn(grid, "Branches", "branches", branchCount);

    grid.addComponentColumn(this::checksCell)
        .setHeader("Checks")
        .setWidth("120px")
        .setFlexGrow(0)
        .setSortable(true)
        .setComparator(Comparator.comparing(repo -> failedChecks.get(repo.name()).size()));

    addScannerColumn(grid, "Dependabot", ScanType.DEPENDABOT);
    addScannerColumn(grid, "Code scanning", ScanType.CODE_SCANNING);
    addScannerColumn(grid, "Secrets", ScanType.SECRET_SCANNING);
    return grid;
  }

  private static Component nameCell(Repo repo) {
    var cell = Ui.repoLink(repo.name());
    if (!repo.privateRepo()) {
      return cell;
    }
    var icon = VaadinIcon.LOCK.create();
    icon.setSize("14px");
    icon.addClassName("muted");
    icon.setTooltipText("Private");
    return Ui.div("link-cell", cell, icon);
  }

  private static void addCountColumn(Grid<Repo> grid, String header, String tab, Map<String, Long> counts) {
    grid.addComponentColumn(repo -> {
      var count = counts.getOrDefault(repo.name(), 0L);
      if (count == 0) {
        return Ui.text("0", "muted");
      }
      return new Anchor(repo.link() + "?tab=" + tab, String.valueOf(count));
    })
        .setHeader(header)
        .setWidth("110px")
        .setFlexGrow(0)
        .setSortable(true)
        .setComparator(Comparator.comparing(repo -> counts.getOrDefault(repo.name(), 0L)));
  }

  private Component checksCell(Repo repo) {
    var failed = failedChecks.get(repo.name());
    if (failed.isEmpty()) {
      return Ui.badge("Passed", "success");
    }
    var badge = Ui.badge(failed.size() + " failed", "error");
    badge.setTitle(failed.stream().map(Result::message).collect(Collectors.joining("\n")));
    return badge;
  }

  private void addScannerColumn(Grid<Repo> grid, String header, ScanType type) {
    grid.addComponentColumn(repo -> SecurityBadge.create(scanners.get(new Key(repo.name(), type))))
        .setHeader(header)
        .setWidth("145px")
        .setFlexGrow(0)
        .setSortable(true)
        .setComparator(Comparator.comparing(repo -> sortingNr(scanners.get(new Key(repo.name(), type)))));
  }

  private static int sortingNr(SecurityScanner scanner) {
    return scanner == null ? -1 : scanner.sort();
  }

  @Override
  public String title() {
    return "Repositories";
  }

  private enum Show {
    ALL("all", "All repositories"),
    ALERTS("alerts", "Critical or high alerts"),
    FAILING("failing", "Failing checks"),
    PULLS("pulls", "With open pull requests");

    private final String key;
    private final String label;

    Show(String key, String label) {
      this.key = key;
      this.label = label;
    }

    private static Show of(String key) {
      for (var show : values()) {
        if (show.key.equals(key)) {
          return show;
        }
      }
      return ALL;
    }
  }
}
