package se.bjurr.maven.gitscm;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns a Git remote URL, in any of the common formats, into the values of a Maven {@code <scm>}
 * section: {@code connection} and {@code developerConnection} in the requested {@link #SSH} or
 * {@link #HTTPS} format, and a browsable HTTPS {@code url}. This mirrors the convention used by
 * GitHub, GitLab, Bitbucket and most self-hosted Git servers, and is applied regardless of which
 * format the Git remote itself happens to use.
 */
final class GitRemoteUrlTranslator {

  static final String SSH = "ssh";
  static final String HTTPS = "https";

  // https://host/path(.git), http://host/path(.git), ssh://[user@]host[:port]/path(.git),
  // git://host/path(.git)
  private static final Pattern SCHEME_URL =
      Pattern.compile("^(?:https?|ssh|git)://(?:[^@/]+@)?([^/:]+)(?::\\d+)?/(.+)$");

  // SCP-like syntax, e.g. git@host:path(.git)
  private static final Pattern SCP_LIKE_URL = Pattern.compile("^[^@/:]+@([^:/]+):(.+)$");

  private GitRemoteUrlTranslator() {}

  static boolean isValidFormat(final String format) {
    return SSH.equalsIgnoreCase(format) || HTTPS.equalsIgnoreCase(format);
  }

  static ScmValues fromRemoteUrl(final String rawUrl, final String tag, final String format) {
    final String trimmed = rawUrl.trim();

    final Matcher schemeMatcher = SCHEME_URL.matcher(trimmed);
    final Matcher scpMatcher = SCP_LIKE_URL.matcher(trimmed);

    final String host;
    final String path;
    if (schemeMatcher.matches()) {
      host = schemeMatcher.group(1);
      path = stripDotGit(stripSlashes(schemeMatcher.group(2)));
    } else if (scpMatcher.matches()) {
      host = scpMatcher.group(1);
      path = stripDotGit(stripSlashes(scpMatcher.group(2)));
    } else {
      // Unrecognized format: use it verbatim for every field, rather than guessing wrong. The
      // requested format cannot be applied, since the host/path cannot be reliably extracted.
      return new ScmValues("scm:git:" + trimmed, "scm:git:" + trimmed, tag, stripDotGit(trimmed));
    }

    final String browsableUrl = "https://" + host + "/" + path;
    final String connectionUrl =
        HTTPS.equalsIgnoreCase(format)
            ? "https://" + host + "/" + path + ".git"
            : "git@" + host + ":" + path + ".git";

    return new ScmValues("scm:git:" + connectionUrl, "scm:git:" + connectionUrl, tag, browsableUrl);
  }

  private static String stripDotGit(final String path) {
    return path.endsWith(".git") ? path.substring(0, path.length() - 4) : path;
  }

  private static String stripSlashes(final String path) {
    int start = 0;
    int end = path.length();
    while (start < end && path.charAt(start) == '/') {
      start++;
    }
    while (end > start && path.charAt(end - 1) == '/') {
      end--;
    }
    return path.substring(start, end);
  }
}
