package se.bjurr.maven.gitscm;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Optional;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.project.MavenProject;

/**
 * Sets the {@code <scm>} section of pom.xml from the Git repository found in the project's
 * directory (or one of its parents). If the {@code <scm>} section is missing, or does not match the
 * Git repository, it is corrected automatically. Set {@code failOnMismatch} to {@code true} to
 * instead fail the build with a clear error, and leave the fixing to a human (or a separate
 * invocation of this goal).
 *
 * <p>Bound to the {@code validate} phase by default, so adding this plugin to a pom.xml with a
 * single, bare {@code <goals><goal>check</goal></goals>} execution is enough to run it on every
 * build. No other configuration is required.
 */
@Mojo(name = "check", defaultPhase = LifecyclePhase.VALIDATE, threadSafe = true)
public class CheckMojo extends AbstractMojo {

  @Parameter(defaultValue = "${project}", readonly = true, required = true)
  private MavenProject project;

  /** Skips this plugin entirely when {@code true}. */
  @Parameter(property = "git-scm.skip", defaultValue = "false")
  private boolean skip;

  /**
   * When {@code true} (the default) and the {@code git} binary is not available on the PATH, this
   * plugin is skipped instead of failing the build. Only relevant for {@code provider=cli} (the
   * default); set to {@code false} to instead fail the build when {@code git} is missing.
   */
  @Parameter(property = "git-scm.skipIfNoGitCli", defaultValue = "true")
  private boolean skipIfNoGitCli;

  /**
   * When {@code true}, a mismatch between the {@code <scm>} section and the Git repository fails
   * the build instead of being fixed automatically. Defaults to {@code false}: the plugin fixes
   * pom.xml and lets the build continue.
   */
  @Parameter(property = "git-scm.failOnMismatch", defaultValue = "false")
  private boolean failOnMismatch;

  /**
   * When {@code true} (the default) and the pom.xml has no {@code <scm>} element at all, this
   * plugin is skipped instead of failing the build, leaving the pom.xml untouched rather than
   * having a new {@code <scm>} section created in it. Set to {@code false} to instead fail the
   * build when no {@code <scm>} element is found. Note that this is independent of {@code
   * failOnMismatch}, which only applies once a {@code <scm>} element already exists.
   */
  @Parameter(property = "git-scm.skipIfNoScmTag", defaultValue = "true")
  private boolean skipIfNoScmTag;

  /** Name of the Git remote to read the repository URL from. */
  @Parameter(property = "git-scm.remote", defaultValue = "origin")
  private String remote;

  /** Value to use for the {@code <tag>} element. */
  @Parameter(property = "git-scm.tag", defaultValue = "HEAD")
  private String tag;

  /**
   * Format to use for {@code <connection>} and {@code <developerConnection>}: {@code ssh} (the
   * default) or {@code https}. Always applied, regardless of whether the Git remote itself is
   * configured with an SSH or HTTPS URL. The browsable {@code <url>} is always HTTPS, since an SSH
   * URL cannot be opened in a browser.
   */
  @Parameter(property = "git-scm.format", defaultValue = "ssh")
  private String format;

  /**
   * Which implementation to use for talking to Git: {@code cli} (default, shells out to the {@code
   * git} binary on the PATH) or {@code jgit} (uses JGit, which must be added as an extra {@code
   * <dependency>} of this plugin in the consuming pom.xml; see the README).
   */
  @Parameter(property = "git-scm.provider", defaultValue = "cli")
  private String provider;

  /** Overrides the auto-detected {@code <connection>} value, instead of deriving it from Git. */
  @Parameter(property = "git-scm.connection")
  private String connectionOverride;

  /**
   * Overrides the auto-detected {@code <developerConnection>} value, instead of deriving it from
   * Git.
   */
  @Parameter(property = "git-scm.developerConnection")
  private String developerConnectionOverride;

  /** Overrides the auto-detected {@code <url>} value, instead of deriving it from Git. */
  @Parameter(property = "git-scm.url")
  private String urlOverride;

  @Override
  public void execute() throws MojoExecutionException, MojoFailureException {
    if (this.skip) {
      this.getLog().info("git-scm-maven-plugin is skipped (git-scm.skip=true).");
      return;
    }

    final File pomFile = this.project.getFile();
    final String pomXml = this.readFile(pomFile);

    if (!PomScmSection.exists(pomXml)) {
      if (this.skipIfNoScmTag) {
        this.getLog()
            .debug(
                "No <scm> section found in "
                    + pomFile.getName()
                    + ", skipping git-scm-maven-plugin (git-scm.skipIfNoScmTag=true).");
        return;
      }
      throw new MojoFailureException(
          "No <scm> section found in "
              + pomFile.getName()
              + ". Add one (even an empty <scm></scm>) to let this plugin fill it in, or remove"
              + " <skipIfNoScmTag>false</skipIfNoScmTag> (or set"
              + " -Dgit-scm.skipIfNoScmTag=true, the default) to ignore pom.xml files without a"
              + " <scm> section.");
    }

    final File basedir = this.project.getBasedir();
    final GitClient gitClient = this.createGitClient();

    final boolean isGitCliAvailable;
    try {
      isGitCliAvailable = gitClient.isAvailable(basedir);
    } catch (final GitClientException e) {
      throw new MojoExecutionException(e.getMessage(), e);
    }
    if (!isGitCliAvailable) {
      if (this.skipIfNoGitCli) {
        this.getLog()
            .info(
                "The 'git' command was not found on the PATH, skipping git-scm-maven-plugin"
                    + " (git-scm.skipIfNoGitCli=true).");
        return;
      }
      throw new MojoExecutionException(
          "The 'git' command was not found on the PATH. Install Git, set"
              + " <provider>jgit</provider> (see the README) to avoid needing the git CLI, or"
              + " remove <skipIfNoGitCli>false</skipIfNoGitCli> (or set"
              + " -Dgit-scm.skipIfNoGitCli=true, the default) to skip this plugin instead of"
              + " failing the build.");
    }

    final boolean isGitRepository;
    try {
      isGitRepository = gitClient.isGitRepository(basedir);
    } catch (final GitClientException e) {
      throw new MojoExecutionException(e.getMessage(), e);
    }
    if (!isGitRepository) {
      this.getLog()
          .warn(
              "No git repository found at or above "
                  + basedir
                  + ", skipping git-scm-maven-plugin.");
      return;
    }

    final Optional<String> remoteUrl;
    try {
      remoteUrl = gitClient.getRemoteUrl(basedir, this.remote);
    } catch (final GitClientException e) {
      throw new MojoExecutionException(e.getMessage(), e);
    }
    if (remoteUrl.isEmpty()) {
      this.getLog()
          .warn(
              "No remote named '"
                  + this.remote
                  + "' is configured in the git repository at "
                  + basedir
                  + ", skipping git-scm-maven-plugin. Set the <remote> parameter if your remote"
                  + " has a different name.");
      return;
    }

    if (!GitRemoteUrlTranslator.isValidFormat(this.format)) {
      throw new MojoExecutionException(
          "Unknown git-scm.format '" + this.format + "', expected 'ssh' or 'https'.");
    }

    ScmValues expected =
        GitRemoteUrlTranslator.fromRemoteUrl(remoteUrl.get(), this.tag, this.format);
    if (this.connectionOverride != null) {
      expected = expected.withConnection(this.connectionOverride);
    }
    if (this.developerConnectionOverride != null) {
      expected = expected.withDeveloperConnection(this.developerConnectionOverride);
    }
    if (this.urlOverride != null) {
      expected = expected.withUrl(this.urlOverride);
    }

    final ScmValues actual = PomScmSection.read(pomXml);

    final List<String> diffs = expected.diff(actual);
    if (diffs.isEmpty()) {
      this.getLog().debug("The <scm> section in " + pomFile.getName() + " already matches git.");
      return;
    }

    final String report = this.buildReport(pomFile, remoteUrl.get(), diffs);

    if (this.failOnMismatch) {
      this.getLog().error(report);
      throw new MojoFailureException(
          "The <scm> section in "
              + pomFile.getName()
              + " does not match the git repository remote '"
              + this.remote
              + "'. See above for details. Either fix the <scm> section by hand, or remove"
              + " <failOnMismatch>true</failOnMismatch> (or set"
              + " -Dgit-scm.failOnMismatch=false, the default) to let this plugin fix it"
              + " automatically on the next build.");
    }

    final String newPomXml = PomScmSection.write(pomXml, expected);
    this.writeFile(pomFile, newPomXml);
    this.getLog().info(report);
    this.getLog().info("Updated the <scm> section in " + pomFile.getName() + " to match git.");
  }

  private GitClient createGitClient() throws MojoExecutionException {
    if ("cli".equalsIgnoreCase(this.provider)) {
      return new CliGitClient();
    }
    if ("jgit".equalsIgnoreCase(this.provider)) {
      try {
        // Force-resolve a JGit class now, rather than letting JGitGitClient's first real method
        // call fail later with a raw NoClassDefFoundError that Maven reports unhelpfully.
        Class.forName(
            "org.eclipse.jgit.storage.file.FileRepositoryBuilder",
            false,
            this.getClass().getClassLoader());
        return new JGitGitClient();
      } catch (final Throwable e) {
        throw new MojoExecutionException(
            "git-scm.provider=jgit was requested, but JGit (org.eclipse.jgit:org.eclipse.jgit)"
                + " was not found on this plugin's classpath. Add it as an extra <dependency> of"
                + " this plugin in your pom.xml. See the README for an example.",
            e);
      }
    }
    throw new MojoExecutionException(
        "Unknown git-scm.provider '" + this.provider + "', expected 'cli' or 'jgit'.");
  }

  private String buildReport(final File pomFile, final String remoteUrl, final List<String> diffs) {
    final StringBuilder sb = new StringBuilder();
    sb.append("The <scm> section in ")
        .append(pomFile.getName())
        .append(" does not match the git repository remote '")
        .append(this.remote)
        .append("' (")
        .append(remoteUrl)
        .append("):\n\n");
    for (final String diff : diffs) {
      sb.append("  ").append(diff.replace("\n", "\n  ")).append('\n');
    }
    return sb.toString().stripTrailing();
  }

  private String readFile(final File file) throws MojoExecutionException {
    try {
      return Files.readString(file.toPath(), StandardCharsets.UTF_8);
    } catch (final IOException e) {
      throw new MojoExecutionException("Could not read " + file, e);
    }
  }

  private void writeFile(final File file, final String content) throws MojoExecutionException {
    try {
      Files.writeString(file.toPath(), content, StandardCharsets.UTF_8);
    } catch (final IOException e) {
      throw new MojoExecutionException("Could not write " + file, e);
    }
  }
}
