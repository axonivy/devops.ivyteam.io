package io.ivyteam.devops.user;

import java.util.Comparator;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.function.ValueProvider;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;

import io.ivyteam.devops.branch.Branch;
import io.ivyteam.devops.branch.BranchRepository;
import io.ivyteam.devops.pullrequest.PullRequest;
import io.ivyteam.devops.pullrequest.PullRequestRepository;
import io.ivyteam.devops.view.Ui;
import io.ivyteam.devops.view.UrlState;
import io.ivyteam.devops.view.View;

@Route("/users")
public class UsersView extends View implements BeforeEnterObserver {

  private static final String SEARCH_KEY = "search";
  private static final String HIDE_BOTS_KEY = "hideBots";

  private final UserRepository users;
  private final PullRequestRepository prs;
  private final BranchRepository branches;

  public UsersView(UserRepository users, PullRequestRepository prs, BranchRepository branches) {
    this.users = users;
    this.prs = prs;
    this.branches = branches;
  }

  @Override
  public void beforeEnter(BeforeEnterEvent event) {
    var grid = new Grid<User>(users.all());
    Ui.style(grid, "No users found");

    grid.addComponentColumn(Ui::userLink)
        .setHeader("Login")
        .setWidth("200px")
        .setFlexGrow(1)
        .setSortable(true)
        .setComparator(Comparator.comparing(User::login, String.CASE_INSENSITIVE_ORDER));

    addTextColumn(grid, "Name", User::name, "140px");
    addCountColumn(grid, "PRs", count(prs.all().stream().map(PullRequest::user)));
    addCountColumn(grid, "Branches", count(branches.all().stream().map(Branch::lastCommitAuthor)));
    addTextColumn(grid, "Email", User::email, "180px");
    addTextColumn(grid, "Company", User::company, "130px");
    addTextColumn(grid, "Location", User::location, "120px");
    addTextColumn(grid, "Bio", User::bio, "130px");

    setContent(Ui.page(toolbar(grid, new UrlState(event.getLocation())), grid));
  }

  private static Map<String, Long> count(Stream<String> logins) {
    return logins.collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
  }

  private static void addCountColumn(Grid<User> grid, String header, Map<String, Long> counts) {
    grid.addColumn(user -> counts.getOrDefault(user.login(), 0L))
        .setHeader(header)
        .setWidth("110px")
        .setFlexGrow(0)
        .setSortable(true);
  }

  private static void addTextColumn(Grid<User> grid, String header, ValueProvider<User, String> value, String width) {
    grid.addColumn(value)
        .setHeader(header)
        .setWidth(width)
        .setFlexGrow(1)
        .setSortable(true)
        .setTooltipGenerator(value::apply)
        .setComparator(Comparator.comparing(value, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));
  }

  private static Component toolbar(Grid<User> grid, UrlState url) {
    var search = Ui.search("Search users", url.get(SEARCH_KEY, ""));
    var hideBots = Ui.hideBots(url.is(HIDE_BOTS_KEY));
    var count = Ui.text("", "result-count");

    var dataView = grid.getListDataView();
    var total = dataView.getItemCount();
    dataView.addFilter(user -> matches(user, search.getValue().trim().toLowerCase()));
    dataView.addFilter(user -> !hideBots.getValue() || !User.isBot(user.login()));

    Runnable refresh = () -> {
      dataView.refreshAll();
      count.setText(Ui.count(dataView.getItemCount(), total, "users"));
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

  private static boolean matches(User user, String search) {
    return Stream.of(user.login(), user.name(), user.email(), user.company(), user.location())
        .filter(Objects::nonNull)
        .anyMatch(value -> value.toLowerCase().contains(search));
  }

  @Override
  public String title() {
    return "Users";
  }
}
