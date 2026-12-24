package io.ivyteam.devops.repo.codeowner;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import io.ivyteam.devops.file.File;
import io.ivyteam.devops.file.FileCache;
import io.ivyteam.devops.repo.Repo;

class TestCodeOwners {

  private static final Repo REPO = Repo.create().name("axonivy/test").build();

  @Test
  void catchAll() {
    assertThat(CodeOwners.mainOwners("* @alex")).containsExactly("alex");
  }

  @Test
  void catchAll_multipleOwners() {
    assertThat(CodeOwners.mainOwners("*  @alex\t@louis\r\n")).containsExactly("alex", "louis");
  }

  @Test
  void catchAll_winsOverMoreSpecificRules() {
    assertThat(CodeOwners.mainOwners("""
        * @alex

        /docker @louis
        /build @louis
        """)).containsExactly("alex");
  }

  @Test
  void catchAll_lastWins() {
    assertThat(CodeOwners.mainOwners("* @alex\n* @louis")).containsExactly("louis");
  }

  @Test
  void noCatchAll_mostRules() {
    assertThat(CodeOwners.mainOwners("""
        /build @alex @louis
        /docker @louis
        /maven @reto
        """)).containsExactly("louis");
  }

  @Test
  void noCatchAll_tie() {
    assertThat(CodeOwners.mainOwners("""
        /build @alex
        /docker @louis
        """)).containsExactly("alex", "louis");
  }

  @Test
  void comments() {
    assertThat(CodeOwners.mainOwners("# * @louis\n* @alex # not @louis")).containsExactly("alex");
  }

  @Test
  void teamAndEmail() {
    assertThat(CodeOwners.mainOwners("* @axonivy/team dev@example.com"))
        .containsExactly("axonivy/team", "dev@example.com");
  }

  @Test
  void noOwners() {
    assertThat(CodeOwners.mainOwners("")).isEmpty();
    assertThat(CodeOwners.mainOwners("/build")).isEmpty();
    assertThat(CodeOwners.mainOwners((String) null)).isEmpty();
  }

  @Test
  void file() {
    var files = new FileCache(List.of(
        file("axonivy/other", ".github/CODEOWNERS", "* @reto"),
        file("axonivy/test", "CODEOWNERS", "* @louis"),
        file("axonivy/test", ".github/CODEOWNERS", "* @alex")));
    assertThat(CodeOwners.mainOwners(REPO, files)).containsExactly("alex");
  }

  @Test
  void file_missing() {
    assertThat(CodeOwners.mainOwners(REPO, new FileCache(List.of()))).isEmpty();
  }

  private static File file(String repository, String path, String content) {
    return File.create().repository(repository).path(path).content(content).build();
  }
}
