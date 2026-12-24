package io.ivyteam.devops.repo.check;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import io.ivyteam.devops.file.File;
import io.ivyteam.devops.file.FileCache;
import io.ivyteam.devops.repo.Repo;

class TestRepoCheck {

  private static final Repo REPO = Repo.create().name("axonivy/test").build();

  @Test
  void missingFiles() {
    var results = RepoCheck.run(REPO, new FileCache(List.of()));
    assertThat(results).filteredOn(r -> !r.success()).hasSize(4);
  }

  @Test
  void allFiles() {
    var files = new FileCache(List.of(
        file("axonivy/test", File.LICENSE, "license"),
        file("axonivy/test", File.SECURITY_MD, "security"),
        file("axonivy/test", File.CODE_OF_CONDUCT_MD, "conduct"),
        file("axonivy/test", File.RENOVATE_JSON, "local>axonivy/renovate-config")));
    assertThat(RepoCheck.run(REPO, files)).allMatch(RepoCheck.Result::success);
  }

  @Test
  void filesOfOtherRepository() {
    var files = new FileCache(List.of(file("axonivy/other", File.LICENSE, "license")));
    assertThat(RepoCheck.run(REPO, files)).filteredOn(r -> !r.success()).hasSize(4);
  }

  private static File file(String repository, String path, String content) {
    return File.create().repository(repository).path(path).content(content).build();
  }
}
