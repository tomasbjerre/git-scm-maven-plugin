package se.bjurr.maven.gitscm;

import java.io.File;
import java.io.IOException;
import java.util.Optional;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;

/**
 * {@link GitClient} implementation backed by <a href="https://www.eclipse.org/jgit/">JGit</a>.
 *
 * <p>This class references JGit classes directly, so it must only be instantiated when JGit is
 * actually present on the plugin's classpath (the {@code git-scm-maven-plugin} itself does not
 * depend on JGit; users opt in by adding it as an extra {@code <dependency>} of the plugin in their
 * own pom.xml). Loading this class without JGit present will fail with a {@link LinkageError},
 * which callers should catch and translate into a helpful error message.
 */
public class JGitGitClient implements GitClient {

  @Override
  public boolean isGitRepository(final File directory) {
    return this.findGitDir(directory) != null;
  }

  @Override
  public Optional<String> getRemoteUrl(final File directory, final String remoteName)
      throws GitClientException {
    final File gitDir = this.findGitDir(directory);
    if (gitDir == null) {
      return Optional.empty();
    }
    try (Repository repository = new FileRepositoryBuilder().setGitDir(gitDir).build()) {
      final String url = repository.getConfig().getString("remote", remoteName, "url");
      return Optional.ofNullable(url);
    } catch (final IOException e) {
      throw new GitClientException("Could not open git repository at " + gitDir, e);
    }
  }

  private File findGitDir(final File directory) {
    return new FileRepositoryBuilder().findGitDir(directory).getGitDir();
  }
}
