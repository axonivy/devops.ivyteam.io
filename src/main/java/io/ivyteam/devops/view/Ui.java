package io.ivyteam.devops.view;

import java.util.List;
import java.util.Objects;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.avatar.AvatarVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.AnchorTarget;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;

import io.ivyteam.devops.repo.Repo;
import io.ivyteam.devops.user.User;
import io.ivyteam.devops.user.UserCache;

/**
 * Building blocks which are shared between the views. The look is defined in
 * styles.css.
 */
public class Ui {

  public static Div div(String className, Component... components) {
    var div = new Div(components);
    div.addClassName(className);
    return div;
  }

  public static Span text(String text, String className) {
    var span = new Span(text);
    span.addClassName(className);
    return span;
  }

  public static Span badge(String text, String... variants) {
    var badge = new Span(text);
    badge.getElement().getThemeList().add("badge");
    for (var variant : variants) {
      badge.getElement().getThemeList().add(variant);
    }
    return badge;
  }

  public static Div page(Component... components) {
    return div("page", components);
  }

  public static Div toolbar(Component... components) {
    return div("toolbar", components);
  }

  public static Div card(String title, String description, Component... content) {
    var card = div("card", new H2(title));
    if (!description.isEmpty()) {
      card.add(new Paragraph(description));
    }
    card.add(content);
    return card;
  }

  public static Div emptyState(VaadinIcon icon, String title, String hint) {
    var i = icon.create();
    return div("empty-state", i, text(title, "empty-state-title"), new Span(hint));
  }

  public static TextField search(String placeholder, String value) {
    var search = new TextField();
    search.addClassName("search");
    search.setPlaceholder(placeholder);
    search.setAriaLabel(placeholder);
    search.setPrefixComponent(VaadinIcon.SEARCH.create());
    search.setClearButtonVisible(true);
    search.setValueChangeMode(ValueChangeMode.LAZY);
    search.setValueChangeTimeout(200);
    search.setValue(value);
    return search;
  }

  public static Checkbox hideBots(boolean value) {
    var checkbox = new Checkbox("Hide bots", value);
    checkbox.setTooltipText("Hide everything created by bots like Renovate or Dependabot");
    return checkbox;
  }

  public static <T> void style(Grid<T> grid, String nothingFound) {
    grid.addThemeVariants(GridVariant.LUMO_NO_BORDER);
    grid.addClassName("data-grid");
    grid.setSizeFull();
    grid.setEmptyStateComponent(emptyState(VaadinIcon.SEARCH, nothingFound, "Try to change or clear the filters."));
  }

  public static String count(int shown, int total, String unit) {
    if (shown == total) {
      return total + " " + unit;
    }
    return shown + " of " + total + " " + unit;
  }

  public static Anchor gitHubLink(String url) {
    var icon = VaadinIcon.EXTERNAL_LINK.create();
    var anchor = new Anchor(url, icon);
    anchor.setTarget(AnchorTarget.BLANK);
    anchor.addClassName("github-link");
    anchor.setAriaLabel("Open on GitHub");
    icon.setTooltipText("Open on GitHub");
    return anchor;
  }

  public static Anchor external(String url, String text) {
    return new Anchor(url, text, AnchorTarget.BLANK);
  }

  public static Component repoLink(String repository) {
    var repo = Repo.create().name(repository).build();
    var slash = repository.indexOf('/') + 1;
    var link = new Anchor(repo.link());
    link.add(text(repository.substring(0, slash), "repo-org"), new Span(repository.substring(slash)));
    link.addClassName("ellipsis");
    link.setTitle(repository);
    return div("link-cell", link, gitHubLink(repo.gitHubLink()));
  }

  public static Component userLink(User user) {
    if (user == null) {
      return new Span();
    }
    var link = new Anchor(user.link(), user.login());
    link.addClassName("ellipsis");
    return div("link-cell", avatar(user.login(), user.avatarUrl()), link, gitHubLink(user.ghLink()));
  }

  /** A single user is shown with its login, multiple users as avatars only. */
  public static Component people(List<User> users) {
    if (users.isEmpty()) {
      return text("–", "muted");
    }
    var cell = div("link-cell");
    for (var user : users) {
      var link = new Anchor(user.link(), avatar(user.login(), user.avatarUrl()));
      link.setTitle(user.login());
      link.setAriaLabel(user.login());
      cell.add(link);
    }
    if (users.size() == 1) {
      var user = users.getFirst();
      var link = new Anchor(user.link(), user.login());
      link.addClassName("ellipsis");
      cell.add(link);
    }
    return cell;
  }

  /** Code owners can be unknown users, teams (org/team) or email addresses. */
  public static Component owners(List<String> owners, UserCache userCache) {
    if (owners.stream().allMatch(User::isLogin)) {
      return people(owners.stream()
          .map(owner -> Objects.requireNonNullElseGet(userCache.get(owner),
              () -> User.create().login(owner).build()))
          .toList());
    }
    var names = String.join(", ", owners);
    var text = text(names, "ellipsis");
    text.setTitle(names);
    return text;
  }

  public static Avatar avatar(String name, String url) {
    var avatar = new Avatar(name);
    if (url != null && !url.isEmpty()) {
      avatar.setImage(url);
    }
    avatar.addThemeVariants(AvatarVariant.LUMO_XSMALL);
    return avatar;
  }

  public static void success(String message) {
    notify(message, 4000, NotificationVariant.LUMO_SUCCESS);
  }

  public static void error(String message) {
    notify(message, 10000, NotificationVariant.LUMO_ERROR);
  }

  private static void notify(String message, int duration, NotificationVariant variant) {
    var notification = Notification.show(message, duration, Notification.Position.BOTTOM_END);
    notification.addThemeVariants(variant);
  }
}
