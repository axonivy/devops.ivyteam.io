package io.ivyteam.devops.repo;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import io.ivyteam.devops.db.Database;
import io.ivyteam.devops.file.File;
import io.ivyteam.devops.file.FileRepository;

class TestRepoRepository {

  private static final Repo REPO = Repo.create()
      .name("axonivy/test")
      .build();

  @TempDir
  Path tempDir;

  Database db;
  RepoRepository repos;

  @BeforeEach
  void beforeEach() {
    db = new Database(tempDir.resolve("test.db"));
    repos = new RepoRepository(db);
  }

  @Test
  void create() {
    repos.create(REPO);
    assertThat(repos.all()).containsExactly(REPO);
  }

  @Test
  void exist() {
    repos.create(REPO);
    assertThat(repos.exist("axonivy/test")).isTrue();
  }

  @Test
  void delete() {
    var other = Repo.create().name("axonivy/other").build();
    repos.create(REPO);
    repos.create(other);
    repos.delete("axonivy/test");
    assertThat(repos.all()).containsExactly(other);
  }

  @Test
  void delete_cascades() {
    repos.create(REPO);
    var files = new FileRepository(db);
    files.create(File.create().repository(REPO.name()).path(File.LICENSE).content("Apache").build());
    repos.delete(REPO.name());
    assertThat(files.all(REPO)).isEmpty();
  }

  @Test
  void delete_nonExisting() {
    repos.delete("axonivy/test");
    assertThat(repos.all()).isEmpty();
  }

  @Test
  void doesNotExist() {
    assertThat(repos.exist("axonivy/test")).isFalse();
  }
}
