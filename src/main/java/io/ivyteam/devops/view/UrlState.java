package io.ivyteam.devops.view;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.router.Location;
import com.vaadin.flow.router.QueryParameters;

/**
 * Keeps filters in the query parameters of the current URL, so that a filtered
 * view can be bookmarked, shared and reloaded.
 */
public class UrlState implements Serializable {

  private final String path;
  private final Map<String, String> params = new LinkedHashMap<>();

  public UrlState(Location location) {
    this.path = location.getPath();
    location.getQueryParameters().getParameters().forEach((key, values) -> {
      if (!values.isEmpty()) {
        params.put(key, values.getFirst());
      }
    });
  }

  public String get(String key, String defaultValue) {
    return params.getOrDefault(key, defaultValue);
  }

  public boolean is(String key) {
    return Boolean.parseBoolean(params.get(key));
  }

  public void set(String key, boolean value) {
    set(key, String.valueOf(value), "false");
  }

  /** Values which are equal to the default are not part of the URL. */
  public void set(String key, String value, String defaultValue) {
    if (value.equals(defaultValue)) {
      params.remove(key);
    } else {
      params.put(key, value);
    }
    var query = params.isEmpty() ? QueryParameters.empty() : QueryParameters.simple(params);
    UI.getCurrent().getPage().getHistory().replaceState(null, new Location(path, query));
  }
}
