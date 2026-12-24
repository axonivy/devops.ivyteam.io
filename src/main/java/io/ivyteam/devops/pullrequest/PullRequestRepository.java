package io.ivyteam.devops.pullrequest;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import io.ivyteam.devops.db.Database;
import io.ivyteam.devops.user.User;
import io.ivyteam.devops.user.UserRepository;

@Repository
public class PullRequestRepository {

  @Autowired
  private Database db;

  @Autowired
  private UserRepository users;

  public PullRequestRepository(Database db, UserRepository users) {
    this.db = db;
    this.users = users;
  }

  public List<PullRequest> all() {
    try (var connection = db.connection()) {
      try (var stmt = connection.prepareStatement("SELECT * FROM pull_request ORDER BY title")) {
        return query(stmt);
      }
    } catch (SQLException ex) {
      throw new RuntimeException(ex);
    }
  }

  public List<PullRequest> findByUser(String userName) {
    try (var connection = db.connection()) {
      try (var stmt = connection.prepareStatement("SELECT * FROM pull_request WHERE user = ? ORDER BY title")) {
        stmt.setString(1, userName);
        return query(stmt);
      }
    } catch (SQLException ex) {
      throw new RuntimeException(ex);
    }
  }

  public List<PullRequest> findByRepository(String repo) {
    try (var connection = db.connection()) {
      try (var stmt = connection.prepareStatement("SELECT * FROM pull_request WHERE repository = ? ORDER BY title")) {
        stmt.setString(1, repo);
        return query(stmt);
      }
    } catch (SQLException ex) {
      throw new RuntimeException(ex);
    }
  }

  public void create(PullRequest pr) {
    ensureUsers(List.of(pr.user()));
    ensureUsers(pr.assignees());
    ensureUsers(pr.reviewers());

    try (var connection = db.connection()) {
      try (var s = connection
          .prepareStatement(
              "INSERT INTO pull_request (repository, id, title, user, branchName, assignees, reviewers) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
        s.setString(1, pr.repository());
        s.setLong(2, pr.id());
        s.setString(3, pr.title());
        s.setString(4, pr.user());
        s.setString(5, pr.branchName());
        s.setString(6, String.join(",", pr.assignees()));
        s.setString(7, String.join(",", pr.reviewers()));
        s.execute();
      }
    } catch (SQLException ex) {
      throw new RuntimeException(ex);
    }
  }

  public Optional<PullRequest> find(String repository, long id) {
    try (var connection = db.connection()) {
      try (var stmt = connection.prepareStatement("SELECT * FROM pull_request WHERE repository = ? AND id = ?")) {
        stmt.setString(1, repository);
        stmt.setLong(2, id);
        return query(stmt).stream().findAny();
      }
    } catch (SQLException ex) {
      throw new RuntimeException(ex);
    }
  }

  public void update(PullRequest pr) {
    ensureUsers(pr.assignees());
    ensureUsers(pr.reviewers());
    try (var connection = db.connection()) {
      try (var s = connection.prepareStatement(
          "UPDATE pull_request SET title = ?, branchName = ?, assignees = ?, reviewers = ? WHERE repository = ? AND id = ?")) {
        s.setString(1, pr.title());
        s.setString(2, pr.branchName());
        s.setString(3, String.join(",", pr.assignees()));
        s.setString(4, String.join(",", pr.reviewers()));
        s.setString(5, pr.repository());
        s.setLong(6, pr.id());
        s.execute();
      }
    } catch (SQLException ex) {
      throw new RuntimeException(ex);
    }
  }

  private void ensureUsers(List<String> logins) {
    for (var login : logins) {
      var user = User.create().login(login).build();
      if (!users.exists(user)) {
        users.create(user);
      }
    }
  }

  public void delete(PullRequest pr) {
    try (var connection = db.connection()) {
      try (var s = connection.prepareStatement("DELETE FROM pull_request WHERE repository = ? AND id = ?")) {
        s.setString(1, pr.repository());
        s.setLong(2, pr.id());
        s.execute();
      }
    } catch (SQLException ex) {
      throw new RuntimeException(ex);
    }
  }

  private List<PullRequest> query(PreparedStatement stmt) throws SQLException {
    try (var result = stmt.executeQuery()) {
      var prs = new ArrayList<PullRequest>();
      while (result.next()) {
        var pr = toPr(result);
        prs.add(pr);
      }
      return prs;
    }
  }

  private PullRequest toPr(ResultSet result) throws SQLException {
    return PullRequest.create()
        .repository(result.getString("repository"))
        .id(result.getLong("id"))
        .title(result.getString("title"))
        .user(result.getString("user"))
        .branchName(result.getString("branchName"))
        .assignees(split(result.getString("assignees")))
        .reviewers(split(result.getString("reviewers")))
        .build();
  }

  private static List<String> split(String logins) {
    return logins.isEmpty() ? List.of() : List.of(logins.split(","));
  }

  public Map<String, Long> countByRepo() {
    try (var connection = db.connection()) {
      try (var s = connection.prepareStatement("SELECT repository, COUNT(*) FROM pull_request GROUP BY repository")) {
        try (var result = s.executeQuery()) {
          var count = new HashMap<String, Long>();
          while (result.next()) {
            var repo = result.getString("repository");
            var counter = result.getLong("COUNT(*)");
            count.put(repo, counter);
          }
          return count;
        }
      }
    } catch (SQLException ex) {
      throw new RuntimeException(ex);
    }
  }
}
