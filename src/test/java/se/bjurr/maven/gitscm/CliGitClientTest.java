package se.bjurr.maven.gitscm;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CliGitClientTest {

  private final CliGitClient client = new CliGitClient();

  @Test
  void isAvailableWhenGitIsOnThePath(@TempDir final Path tempDir) throws Exception {
    assertThat(this.client.isAvailable(tempDir.toFile())).isTrue();
  }

  @Test
  void findsNoRepositoryInAPlainDirectory(@TempDir final Path tempDir) throws Exception {
    assertThat(this.client.isGitRepository(tempDir.toFile())).isFalse();
  }

  @Test
  void findsRepositoryAndRemoteUrl(@TempDir final Path tempDir) throws Exception {
    final File dir = tempDir.toFile();
    this.git(dir, "init", "-q");
    this.git(dir, "remote", "add", "origin", "git@github.com:a/b.git");

    assertThat(this.client.isGitRepository(dir)).isTrue();
    assertThat(this.client.getRemoteUrl(dir, "origin"))
        .isEqualTo(Optional.of("git@github.com:a/b.git"));
  }

  @Test
  void findsRepositoryFromASubdirectory(@TempDir final Path tempDir) throws Exception {
    final File dir = tempDir.toFile();
    this.git(dir, "init", "-q");
    this.git(dir, "remote", "add", "origin", "https://example.com/a/b.git");
    final File subDir = new File(dir, "module-a");
    subDir.mkdirs();

    assertThat(this.client.isGitRepository(subDir)).isTrue();
    assertThat(this.client.getRemoteUrl(subDir, "origin"))
        .isEqualTo(Optional.of("https://example.com/a/b.git"));
  }

  @Test
  void returnsEmptyWhenRemoteIsNotConfigured(@TempDir final Path tempDir) throws Exception {
    final File dir = tempDir.toFile();
    this.git(dir, "init", "-q");

    assertThat(this.client.getRemoteUrl(dir, "origin")).isEmpty();
  }

  private void git(final File dir, final String... args) throws IOException, InterruptedException {
    final String[] command = new String[args.length + 3];
    command[0] = "git";
    command[1] = "-C";
    command[2] = dir.getAbsolutePath();
    System.arraycopy(args, 0, command, 3, args.length);
    final Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
    process.getInputStream().readAllBytes();
    process.waitFor();
  }
}
