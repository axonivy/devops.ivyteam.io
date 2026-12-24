package io.ivyteam.devops.repo.check;

import java.util.List;

import io.ivyteam.devops.file.File;
import io.ivyteam.devops.file.FileCache;
import io.ivyteam.devops.repo.Repo;

public interface RepoCheck {

  Result check(Repo repo);

  public static List<Result> run(Repo repo, FileCache files) {
    return all(files).stream()
        .map(check -> check.check(repo))
        .toList();
  }

  private static List<RepoCheck> all(FileCache files) {
    return List.of(
        new RenovateRepoCheck(files),
        new FileExistsRepoCheck(files, File.LICENSE),
        new FileExistsRepoCheck(files, File.CODE_OF_CONDUCT_MD),
        new FileExistsRepoCheck(files, File.SECURITY_MD),
        new VulnerabilityScanningEnabledRepoCheck());
  }

  public record Result(boolean success, String message) {

    public static Result success(String message) {
      return new Result(true, message);
    }

    public static Result failed(String message) {
      return new Result(false, message);
    }
  }
}
