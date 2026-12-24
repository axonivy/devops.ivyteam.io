package io.ivyteam.devops.settings;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TestSettingsManager {

  @TempDir
  java.nio.file.Path tempDir;

  @Test
  void get() {
    var manager = new SettingsManager(tempDir.resolve("abc.properties"));
    var settings = manager.get();
    assertThat(settings.gitHubAppId()).isEmpty();
  }

  @Test
  void set() {
    var manager = new SettingsManager(tempDir.resolve("abc.properties"));
    var settings = manager.get();
    settings.gitHubAppId("myorg");
    manager.save(settings);

    settings = manager.get();
    assertThat(settings.gitHubAppId()).isEqualTo("myorg");
  }

  @Test
  void saveShorterSettings() {
    var manager = new SettingsManager(tempDir.resolve("abc.properties"));
    var settings = manager.get();
    settings.autolinkUrl("https://example.com/a/very/long/url/".repeat(20));
    manager.save(settings);

    settings.autolinkUrl("");
    manager.save(settings);
    assertThat(tempDir.resolve("abc.properties")).content().doesNotContain("very/long/url");
  }
}
