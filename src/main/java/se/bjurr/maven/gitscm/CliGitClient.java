package se.bjurr.maven.gitscm;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Default {@link GitClient} implementation. Shells out to the {@code git} binary on the PATH, so it
 * works without adding any extra dependency to the plugin.
 */
public class CliGitClient implements GitClient {

  private static final int TIMEOUT_SECONDS = 10;

  @Override
  public boolean isAvailable(final File directory) {
    try {
      final Process process = new ProcessBuilder("git", "--version").directory(directory).start();
      this.readAll(process.getInputStream());
      this.readAll(process.getErrorStream());
      process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS);
      return true;
    } catch (final IOException e) {
      // The 'git' binary itself could not be started, e.g. it is not on the PATH.
      return false;
    } catch (final InterruptedException e) {
      Thread.currentThread().interrupt();
      return true;
    }
  }

  @Override
  public boolean isGitRepository(final File directory) throws GitClientException {
    final GitResult result = this.runGit(directory, "rev-parse", "--is-inside-work-tree");
    return result.exitCode == 0 && result.stdout.trim().equals("true");
  }

  @Override
  public Optional<String> getRemoteUrl(final File directory, final String remoteName)
      throws GitClientException {
    final GitResult result =
        this.runGit(directory, "config", "--get", "remote." + remoteName + ".url");
    if (result.exitCode != 0) {
      return Optional.empty();
    }
    final String url = result.stdout.trim();
    return url.isEmpty() ? Optional.empty() : Optional.of(url);
  }

  private GitResult runGit(final File directory, final String... args) throws GitClientException {
    final String[] command = new String[args.length + 3];
    command[0] = "git";
    command[1] = "-C";
    command[2] = directory.getAbsolutePath();
    System.arraycopy(args, 0, command, 3, args.length);

    final Process process;
    try {
      process = new ProcessBuilder(command).start();
    } catch (final IOException e) {
      throw new GitClientException(
          "Could not run the 'git' command. Make sure Git is installed and available on the"
              + " PATH, or set <provider>jgit</provider> to use JGit instead. Command was: "
              + String.join(" ", command),
          e);
    }

    final String stdout;
    try {
      stdout = this.readAll(process.getInputStream());
      this.readAll(process.getErrorStream());
      if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
        process.destroyForcibly();
        throw new GitClientException(
            "Timed out after " + TIMEOUT_SECONDS + "s running: " + String.join(" ", command));
      }
    } catch (final IOException e) {
      throw new GitClientException("Could not read output of: " + String.join(" ", command), e);
    } catch (final InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new GitClientException("Interrupted while running: " + String.join(" ", command), e);
    }

    return new GitResult(process.exitValue(), stdout);
  }

  private String readAll(final InputStream in) throws IOException {
    return new String(in.readAllBytes(), StandardCharsets.UTF_8);
  }

  private static final class GitResult {
    private final int exitCode;
    private final String stdout;

    private GitResult(final int exitCode, final String stdout) {
      this.exitCode = exitCode;
      this.stdout = stdout;
    }
  }
}
