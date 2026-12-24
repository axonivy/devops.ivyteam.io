package io.ivyteam.devops.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.TabSheet;

/**
 * Tabs which remember the selected tab in the URL.
 */
public class UrlTabs extends TabSheet {

  private static final String TAB_KEY = "tab";

  private final UrlState url;

  public UrlTabs(UrlState url) {
    this.url = url;
    setSizeFull();
  }

  public void addTab(String id, String label, Component content) {
    addTab(id, new Tab(label), content);
  }

  public void addTab(String id, String label, int count, Component content) {
    addTab(id, new Tab(new Span(label), Ui.badge(String.valueOf(count), "contrast", "pill", "small")), content);
  }

  private void addTab(String id, Tab tab, Component content) {
    tab.setId("tab-" + id);
    add(tab, content);
  }

  /** Call this after all tabs are added. */
  public UrlTabs restoreSelection() {
    var first = idOf(getTabAt(0));
    var selected = url.get(TAB_KEY, first);
    for (int i = 0; i < getTabCount(); i++) {
      if (idOf(getTabAt(i)).equals(selected)) {
        setSelectedIndex(i);
      }
    }
    addSelectedChangeListener(e -> url.set(TAB_KEY, idOf(e.getSelectedTab()), first));
    return this;
  }

  private static String idOf(Tab tab) {
    return tab.getId().orElseThrow().substring("tab-".length());
  }
}
