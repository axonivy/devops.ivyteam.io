package io.ivyteam.devops.file;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.ivyteam.devops.repo.Repo;

public class FileCache {

  private final Map<CacheKey, File> files = new HashMap<>();

  public FileCache(List<File> all) {
    for (var file : all) {
      files.put(new CacheKey(file.repository(), file.path()), file);
    }
  }

  public File byPath(Repo repo, String path) {
    return files.get(new CacheKey(repo.name(), path));
  }

  private record CacheKey(String repository, String path) {
  }
}
