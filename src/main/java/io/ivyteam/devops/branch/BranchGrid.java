package io.ivyteam.devops.branch;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridSortOrder;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;

import io.ivyteam.devops.pullrequest.PullRequestCache;
import io.ivyteam.devops.settings.SettingsManager;
import io.ivyteam.devops.user.User;
import io.ivyteam.devops.user.UserCache;
import io.ivyteam.devops.view.RelativeTime;
import io.ivyteam.devops.view.Ui;
import io.ivyteam.devops.view.UrlState;

public class BranchGrid {

  private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
      .withZone(ZoneId.systemDefault());
  private static final String PREFIXES_KEY = "filter";
  private static final String SEARCH_KEY = "search";
  private static final String HIDE_BOTS_KEY = "hideBots";

  private final List<Branch> branches;
  private final PullRequestCache prCache;
  private final UserCache userCache;
  private final UrlState url;
  private boolean showRepository = true;
  private boolean showAuthor = true;

  public BranchGrid(List<Branch> branches, PullRequestCache prCache, UserCache userCache, UrlState url) {
    this.branches = branches;
    this.prCache = prCache;
    this.userCache = userCache;
    this.url = url;
  }

  public BranchGrid withoutRepository() {
    showRepository = false;
    return this;
  }

  public BranchGrid withoutAuthor() {
    showAuthor = false;
    return this;
  }

  public Component create() {
    var grid = new Grid<Branch>(branches);
    Ui.style(grid, "No branches found");

    grid.addComponentColumn(BranchGrid::branchLink)
        .setHeader("Branch")
        .setWidth("280px")
        .setFlexGrow(3)
        .setSortable(true)
        .setComparator(Comparator.comparing(Branch::name));

    if (showRepository) {
      grid.addComponentColumn(branch -> Ui.repoLink(branch.repository()))
          .setHeader("Repository")
          .setWidth("240px")
          .setFlexGrow(2)
          .setSortable(true)
          .setComparator(Comparator.comparing(Branch::repository));
    }

    grid.addComponentColumn(this::pullRequests)
        .setHeader("PR")
        .setWidth("110px")
        .setFlexGrow(0);

    if (showAuthor) {
      grid.addComponentColumn(branch -> Ui.userLink(userCache.get(branch.lastCommitAuthor())))
          .setHeader("Last commit by")
          .setWidth("210px")
          .setFlexGrow(1)
          .setSortable(true)
          .setComparator(Comparator.comparing(Branch::lastCommitAuthor));
    }

    var updated = grid.addComponentColumn(BranchGrid::updated)
        .setHeader("Updated")
        .setWidth("150px")
        .setFlexGrow(0)
        .setSortable(true)
        .setComparator(Comparator.comparing(Branch::authoredDate));
    grid.sort(GridSortOrder.desc(updated).build());

    return Ui.page(toolbar(grid), grid);
  }

  private Component toolbar(Grid<Branch> grid) {
    var defaultPrefixes = SettingsManager.INSTANCE.get().excludedBranchPrefixes();

    var search = Ui.search("Search branches", url.get(SEARCH_KEY, ""));

    var excluded = new TextField();
    excluded.addClassName("exclude");
    excluded.setPrefixComponent(Ui.text("Exclude", "muted"));
    excluded.setAriaLabel("Branch prefixes to exclude");
    excluded.setPlaceholder("main,release/,stale/");
    excluded.setTooltipText("Hides branches which start with one of these comma separated prefixes");
    excluded.setClearButtonVisible(true);
    excluded.setValueChangeMode(ValueChangeMode.LAZY);
    excluded.setValue(url.get(PREFIXES_KEY, defaultPrefixes));

    var hideBots = Ui.hideBots(showAuthor && url.is(HIDE_BOTS_KEY));
    hideBots.setVisible(showAuthor);
    var count = Ui.text("", "result-count");

    var dataView = grid.getListDataView();
    dataView.addFilter(new SearchFilter(search));
    dataView.addFilter(new ExcludedBranchesFilter(excluded));
    dataView.addFilter(branch -> !hideBots.getValue() || !User.isBot(branch.lastCommitAuthor()));

    Runnable refresh = () -> {
      dataView.refreshAll();
      count.setText(Ui.count(dataView.getItemCount(), branches.size(), "branches"));
    };
    search.addValueChangeListener(e -> {
      url.set(SEARCH_KEY, e.getValue(), "");
      refresh.run();
    });
    excluded.addValueChangeListener(e -> {
      url.set(PREFIXES_KEY, e.getValue(), defaultPrefixes);
      refresh.run();
    });
    hideBots.addValueChangeListener(e -> {
      url.set(HIDE_BOTS_KEY, e.getValue());
      refresh.run();
    });
    refresh.run();

    return Ui.toolbar(search, excluded, hideBots, count);
  }

  private static Component branchLink(Branch branch) {
    var link = Ui.external(branch.ghLink(), branch.name());
    link.addClassName("ellipsis");
    link.setTitle(branch.name());
    var cell = Ui.div("link-cell", link);
    if (branch.protectedBranch()) {
      var icon = VaadinIcon.LOCK.create();
      icon.setSize("14px");
      icon.addClassName("muted");
      icon.setTooltipText("Protected branch");
      cell.add(icon);
    }
    return cell;
  }

  private Component pullRequests(Branch branch) {
    var cell = Ui.div("link-cell");
    for (var pr : prCache.get(branch.repository(), branch.name())) {
      var link = Ui.external(pr.ghLink(), "#" + pr.id());
      link.setTitle(pr.title());
      cell.add(link);
    }
    return cell;
  }

  private static Component updated(Branch branch) {
    var time = Instant.ofEpochMilli(branch.authoredDate().getTime());
    var text = new Span(RelativeTime.format(time, Instant.now()));
    text.setTitle(DATE_FORMAT.format(time));
    return text;
  }
}
