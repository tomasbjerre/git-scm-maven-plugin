package se.bjurr.maven.gitscm;

import java.io.File;
import java.util.Optional;

/**
 * Looks up Git remote information for a working directory. Implementations may shell out to the
 * {@code git} CLI, or use a library such as JGit.
 */
public interface GitClient {

  /**
   * Returns {@code true} if this client is usable at all, e.g. the {@code git} binary is present on
   * the PATH. Implementations that do not depend on an external binary can always return {@code
   * true}.
   */
  default boolean isAvailable(final File directory) throws GitClientException {
    return true;
  }

  /** Returns {@code true} if {@code directory}, or one of its parents, is a Git repository. */
  boolean isGitRepository(File directory) throws GitClientException;

  /**
   * Returns the configured URL of the given remote, as found in the Git repository that contains
   * {@code directory}. Returns {@link Optional#empty()} if no such remote is configured.
   */
  Optional<String> getRemoteUrl(File directory, String remoteName) throws GitClientException;
}
