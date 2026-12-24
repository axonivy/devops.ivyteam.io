package io.ivyteam.devops.view;

import java.util.Set;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.contextmenu.SubMenu;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.SvgIcon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.menubar.MenuBarVariant;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.page.ColorScheme;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.HasDynamicTitle;

import io.ivyteam.devops.security.UserSession;
import jakarta.annotation.security.PermitAll;

@PermitAll
public abstract class View extends AppLayout implements HasDynamicTitle {

  protected final H1 title;
  private final Div titleExtras = Ui.div("title-extras");
  private final Div actions = Ui.div("header-actions");
  private final SideNavItem repositories = new SideNavItem("Repositories", "/", VaadinIcon.DATABASE.create());

  public View() {
    UI.getCurrent().getPage().setColorScheme(ColorSchemePreference.get());

    title = new H1(title());
    var toggle = new DrawerToggle();
    toggle.setAriaLabel("Toggle menu");
    addToNavbar(toggle, Ui.div("title-bar", title, titleExtras), actions, userMenu());

    var scroller = new Scroller(sideNav());
    scroller.addClassName("nav-scroller");
    addToDrawer(brand(), scroller);
    setPrimarySection(Section.DRAWER);
  }

  private Component brand() {
    var logo = new Image("icons/axonivy.svg", "");
    var brand = new Anchor("/", logo, new Span("DevOps"));
    brand.addClassName("brand");
    return brand;
  }

  private SideNav sideNav() {
    var users = new SideNavItem("Users", "/users", VaadinIcon.USERS.create());
    users.setMatchNested(true);

    var sideNav = new SideNav();
    sideNav.addItem(repositories);
    sideNav.addItem(new SideNavItem("Pull Requests", "/pulls", new SvgIcon("assets/pull-request.svg")));
    sideNav.addItem(new SideNavItem("Branches", "/branches", VaadinIcon.BRANCH.create()));
    sideNav.addItem(users);
    sideNav.addItem(new SideNavItem("Jobs", "/jobs", VaadinIcon.PLAY_CIRCLE.create()));
    sideNav.addItem(new SideNavItem("Settings", "/settings", VaadinIcon.COG.create()));
    return sideNav;
  }

  private Component userMenu() {
    var user = ApplicationContextUtil.getBean(UserSession.class).user();
    var ui = UI.getCurrent();

    var menuBar = new MenuBar();
    menuBar.addThemeVariants(MenuBarVariant.LUMO_TERTIARY_INLINE);
    menuBar.addClassName("user-menu");
    var menu = menuBar.addItem(Ui.avatar(user.username(), user.avatarUrl()));
    menu.setAriaLabel("User menu of " + user.username());

    var items = menu.getSubMenu();
    items.addItem("My work", _ -> ui.navigate("users/" + user.username()));
    if (!user.profileUrl().isEmpty()) {
      items.addItem("GitHub profile", _ -> ui.getPage().open(user.profileUrl()));
    }
    addColorSchemes(ui, items.addItem("Appearance").getSubMenu());
    items.addSeparator();
    items.addItem("Log out", _ -> ui.navigate("logout"));
    return menuBar;
  }

  private void addColorSchemes(UI ui, SubMenu menu) {
    var current = ColorSchemePreference.get();
    addColorScheme(ui, menu, "Light", ColorScheme.Value.LIGHT, current);
    addColorScheme(ui, menu, "Dark", ColorScheme.Value.DARK, current);
    addColorScheme(ui, menu, "Same as system", ColorScheme.Value.SYSTEM, current);
  }

  private void addColorScheme(UI ui, SubMenu menu, String label, ColorScheme.Value scheme, ColorScheme.Value current) {
    var item = menu.addItem(label);
    item.setCheckable(true);
    item.setChecked(scheme == current);
    item.addClickListener(_ -> {
      menu.getItems().forEach(other -> other.setChecked(other == item));
      ColorSchemePreference.set(ui, scheme);
    });
  }

  public String title() {
    return "";
  }

  @Override
  public String getPageTitle() {
    var text = title.getText();
    return text.isEmpty() ? "ivyTeam DevOps" : text + " · ivyTeam DevOps";
  }

  /** Shown next to the title, replaces what was there before. */
  protected void setTitleExtras(Component... components) {
    titleExtras.removeAll();
    titleExtras.add(components);
  }

  /** Buttons on the right side of the header, replaces what was there before. */
  protected void setActions(Component... components) {
    actions.removeAll();
    actions.add(components);
  }

  /** Highlights "Repositories" in the navigation for the given page too. */
  protected void highlightRepositoriesFor(String path) {
    repositories.setPathAliases(Set.of(path));
  }
}
