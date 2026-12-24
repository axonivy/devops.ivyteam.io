package io.ivyteam.devops.pullrequest;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Stream;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.grid.Grid;

import io.ivyteam.devops.user.User;
import io.ivyteam.devops.user.UserCache;
import io.ivyteam.devops.view.Ui;
import io.ivyteam.devops.view.UrlState;

public class PullRequestGrid {

  private static final String SEARCH_KEY = "prSearch";
  private static final String HIDE_BOTS_KEY = "prHideBots";

  private final List<PullRequest> prs;
  private final UserCache userCache;
  private final UrlState url;
  private boolean showRepository = true;
  private boolean showAuthor = true;

  public PullRequestGrid(List<PullRequest> prs, UserCache userCache, UrlState url) {
    this.prs = prs;
    this.userCache = userCache;
    this.url = url;
  }

  public PullRequestGrid withoutRepository() {
    showRepository = false;
    return this;
  }

  public PullRequestGrid withoutAuthor() {
    showAuthor = false;
    return this;
  }

  public Component create() {
    var grid = new Grid<PullRequest>(prs);
    Ui.style(grid, "No pull requests found");

    grid.addComponentColumn(PullRequestGrid::prLink)
        .setHeader("Pull request")
        .setWidth("270px")
        .setFlexGrow(4)
        .setSortable(true)
        .setComparator(Comparator.comparing(PullRequest::title, String.CASE_INSENSITIVE_ORDER));

    grid.addColumn(pr -> "#" + pr.id())
        .setHeader("ID")
        .setWidth("90px")
        .setFlexGrow(0)
        .setSortable(true)
        .setComparator(Comparator.comparing(PullRequest::id));

    if (showRepository) {
      grid.addComponentColumn(pr -> Ui.repoLink(pr.repository()))
          .setHeader("Repository")
          .setWidth("220px")
          .setFlexGrow(2)
          .setSortable(true)
          .setComparator(Comparator.comparing(PullRequest::repository));
    }

    if (showAuthor) {
      grid.addComponentColumn(pr -> Ui.userLink(userCache.get(pr.user())))
          .setHeader("Author")
          .setWidth("190px")
          .setFlexGrow(1)
          .setSortable(true)
          .setComparator(Comparator.comparing(PullRequest::user));
    }

    addPeopleColumn(grid, "Assignees", PullRequest::assignees);
    addPeopleColumn(grid, "Reviewers", PullRequest::reviewers);

    return Ui.page(toolbar(grid), grid);
  }

  private void addPeopleColumn(Grid<PullRequest> grid, String header, Function<PullRequest, List<String>> logins) {
    grid.addComponentColumn(pr -> Ui.people(logins.apply(pr).stream()
        .map(userCache::get)
        .filter(Objects::nonNull)
        .toList()))
        .setHeader(header)
        .setWidth("160px")
        .setFlexGrow(1)
        .setSortable(true)
        .setComparator(Comparator.comparing(pr -> String.join(",", logins.apply(pr)), String.CASE_INSENSITIVE_ORDER));
  }

  private Component toolbar(Grid<PullRequest> grid) {
    var search = Ui.search("Search pull requests", url.get(SEARCH_KEY, ""));
    var hideBots = Ui.hideBots(showAuthor && url.is(HIDE_BOTS_KEY));
    hideBots.setVisible(showAuthor);
    var count = Ui.text("", "result-count");

    var dataView = grid.getListDataView();
    dataView.addFilter(pr -> matches(pr, search.getValue().trim().toLowerCase()));
    dataView.addFilter(pr -> !hideBots.getValue() || !User.isBot(pr.user()));

    Runnable refresh = () -> {
      dataView.refreshAll();
      count.setText(Ui.count(dataView.getItemCount(), prs.size(), "pull requests"));
    };
    search.addValueChangeListener(e -> {
      url.set(SEARCH_KEY, e.getValue(), "");
      refresh.run();
    });
    hideBots.addValueChangeListener(e -> {
      url.set(HIDE_BOTS_KEY, e.getValue());
      refresh.run();
    });
    refresh.run();

    return Ui.toolbar(search, hideBots, count);
  }

  private static boolean matches(PullRequest pr, String search) {
    return pr.title().toLowerCase().contains(search)
        || pr.repository().toLowerCase().contains(search)
        || pr.user().toLowerCase().contains(search)
        || ("#" + pr.id()).contains(search)
        || Stream.concat(pr.assignees().stream(), pr.reviewers().stream())
            .anyMatch(login -> login.toLowerCase().contains(search));
  }

  private static Component prLink(PullRequest pr) {
    var link = Ui.external(pr.ghLink(), pr.title());
    link.addClassName("ellipsis");
    link.setTitle(pr.title());
    return Ui.div("link-cell", link);
  }
}
