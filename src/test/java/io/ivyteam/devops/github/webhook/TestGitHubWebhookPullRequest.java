package io.ivyteam.devops.github.webhook;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import io.ivyteam.devops.db.Database;
import io.ivyteam.devops.github.webhook.GitHubWebhookController.Head;
import io.ivyteam.devops.github.webhook.GitHubWebhookController.PrDetail;
import io.ivyteam.devops.github.webhook.GitHubWebhookController.PullRequestBean;
import io.ivyteam.devops.github.webhook.GitHubWebhookController.Repository;
import io.ivyteam.devops.github.webhook.GitHubWebhookController.User;
import io.ivyteam.devops.pullrequest.PullRequest;
import io.ivyteam.devops.pullrequest.PullRequestRepository;
import io.ivyteam.devops.repo.Repo;
import io.ivyteam.devops.repo.RepoRepository;
import io.ivyteam.devops.user.UserRepository;

class TestGitHubWebhookPullRequest {

  private static final String REPO = "axonivy/test";

  @TempDir
  Path tempDir;

  private GitHubWebhookController controller;

  @BeforeEach
  void beforeEach() {
    var db = new Database(tempDir.resolve("test.db"));
    new RepoRepository(db).create(Repo.create().name(REPO).build());
    controller = new GitHubWebhookController();
    controller.prs = new PullRequestRepository(db, new UserRepository(db));
  }

  @Test
  void edited_changesTitle() {
    send("opened", "Old title", List.of(), List.of(), null);
    send("edited", "New title", List.of(), List.of(), null);
    assertThat(pr().title()).isEqualTo("New title");
  }

  @Test
  void edited_unknownPullRequest() {
    send("edited", "Title", List.of(), List.of(), null);
    assertThat(controller.prs.all()).isEmpty();
  }

  @Test
  void assigned_unassigned() {
    send("opened", "Title", List.of(), List.of(), null);
    send("assigned", "Title", List.of("bruce"), List.of(), null);
    assertThat(pr().assignees()).containsExactly("bruce");
    send("unassigned", "Title", List.of(), List.of(), null);
    assertThat(pr().assignees()).isEmpty();
  }

  @Test
  void reviewers() {
    send("opened", "Title", List.of(), List.of("bruce"), null);
    // bruce has submitted the review, GitHub does not send him anymore
    send("review_requested", "Title", List.of(), List.of("clark"), "clark");
    assertThat(pr().reviewers()).containsExactly("bruce", "clark");
    send("review_request_removed", "Title", List.of(), List.of(), "clark");
    assertThat(pr().reviewers()).containsExactly("bruce");
  }

  @Test
  void closed_reopened() {
    send("opened", "Title", List.of(), List.of(), null);
    send("closed", "Title", List.of(), List.of(), null);
    assertThat(controller.prs.all()).isEmpty();
    send("reopened", "Title", List.of(), List.of(), null);
    assertThat(controller.prs.all()).hasSize(1);
  }

  private PullRequest pr() {
    return controller.prs.find(REPO, 1).orElseThrow();
  }

  private void send(String action, String title, List<String> assignees, List<String> reviewers, String reviewer) {
    var detail = new PrDetail(1, title, new User("alex"), new Head("feature"), users(assignees.stream()),
        users(reviewers.stream()));
    controller.pr(new PullRequestBean(action, detail, new Repository(REPO),
        reviewer == null ? null : new User(reviewer)));
  }

  private static List<User> users(Stream<String> logins) {
    return logins.map(User::new).toList();
  }
}
