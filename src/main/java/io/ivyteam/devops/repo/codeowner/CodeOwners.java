package io.ivyteam.devops.repo.codeowner;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import io.ivyteam.devops.file.File;
import io.ivyteam.devops.file.FileCache;
import io.ivyteam.devops.repo.Repo;

/**
 * Evaluates the main code owners of a repository from its CODEOWNERS file.
 */
public class CodeOwners {

  private static final Set<String> CATCH_ALL = Set.of("*", "**", "/**");

  public static List<String> mainOwners(Repo repo, FileCache files) {
    return File.CODEOWNERS.stream()
        .map(path -> files.byPath(repo, path))
        .filter(Objects::nonNull)
        .findFirst()
        .map(file -> mainOwners(file.content()))
        .orElse(List.of());
  }

  /**
   * The main owners are the owners of the catch-all rule. Without such a rule,
   * these are the owners with the most rules, multiple if they are tied.
   */
  static List<String> mainOwners(String content) {
    if (content == null) {
      return List.of();
    }
    var rules = parse(content);
    // the last matching rule wins on GitHub
    return rules.reversed().stream()
        .filter(rule -> CATCH_ALL.contains(rule.pattern))
        .findFirst()
        .map(Rule::owners)
        .orElseGet(() -> mostRules(rules));
  }

  private static List<String> mostRules(List<Rule> rules) {
    var counts = new LinkedHashMap<String, Integer>();
    for (var rule : rules) {
      for (var owner : rule.owners) {
        counts.merge(owner, 1, Integer::sum);
      }
    }
    var max = counts.values().stream().mapToInt(Integer::intValue).max().orElse(0);
    return counts.entrySet().stream()
        .filter(entry -> entry.getValue() == max)
        .map(entry -> entry.getKey())
        .toList();
  }

  private static List<Rule> parse(String content) {
    var rules = new ArrayList<Rule>();
    for (var line : content.lines().toList()) {
      var tokens = line.replaceFirst("(^|\\s)#.*", "").trim().split("\\s+");
      var owners = Arrays.stream(tokens)
          .skip(1)
          .filter(token -> token.contains("@"))
          .map(token -> token.startsWith("@") ? token.substring(1) : token)
          .distinct()
          .toList();
      if (!owners.isEmpty()) {
        rules.add(new Rule(tokens[0], owners));
      }
    }
    return rules;
  }

  private record Rule(String pattern, List<String> owners) {
  }
}
