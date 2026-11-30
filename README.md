# Git SCM Maven Plugin
[![Maven Central](https://img.shields.io/maven-central/v/se.bjurr.maven/git-scm-maven-plugin.svg?label=Maven%20Central)](https://central.sonatype.com/artifact/se.bjurr.maven/git-scm-maven-plugin)

This is a Maven plugin that sets the `<scm>` section of `pom.xml` from the Git repository found in
the current working directory (or one of its parent directories).

It can:

 * Add a missing `<scm>` section, or correct one that does not match the Git repository.
 * Optionally fail the build instead, with a clear error, so a human decides what to do.
 * Be added to a pom.xml with a single, bare `<goals><goal>check</goal></goals>`. No `<phase>` and
   no `<configuration>` is needed to make it run automatically on every build.

By default nothing in `pom.xml` is touched when the `<scm>` section is already correct, so the
plugin never creates unnecessary diffs.

## Usage ##

### In pom.xml, running automatically on every build ###

The plugin binds itself to the `validate` phase, so the execution only needs to name the goal:

```xml
  <build>
    <plugins>
      <plugin>
        <groupId>se.bjurr.maven</groupId>
        <artifactId>git-scm-maven-plugin</artifactId>
        <version>X</version>
        <executions>
          <execution>
            <goals>
              <goal>check</goal>
            </goals>
          </execution>
        </executions>
      </plugin>
    </plugins>
  </build>
```

With just that, `mvn validate` (or any later phase) will:

 * Look up the `origin` remote of the Git repository in the project's directory.
 * Compare it to the `<scm>` section already in `pom.xml`.
 * Add or correct the `<scm>` section if it does not match, and let the build continue.

All configuration is optional. To fail the build instead of fixing it automatically, and to tweak
other defaults:

```xml
  <build>
    <plugins>
      <plugin>
        <groupId>se.bjurr.maven</groupId>
        <artifactId>git-scm-maven-plugin</artifactId>
        <version>X</version>
        <executions>
          <execution>
            <goals>
              <goal>check</goal>
            </goals>
            <configuration>
              <!-- Fails the build, with a clear error, instead of fixing pom.xml when the
                   <scm> section is present but does not match git.
                   Default is false: pom.xml is fixed and the build continues. -->
              <failOnMismatch>false</failOnMismatch>
              <!-- Skips this plugin when pom.xml has no <scm> section at all, instead of failing
                   the build. Default is true: such a pom.xml is left untouched and ignored,
                   rather than having a new <scm> section created in it. Add an empty <scm></scm>
                   to opt a pom.xml into being filled in automatically. -->
              <skipIfNoScmTag>true</skipIfNoScmTag>
              <!-- Skips this plugin entirely. -->
              <skip>false</skip>
              <!-- Skips this plugin if the git CLI is not available on the PATH, instead of
                   failing the build. Only relevant for provider=cli (the default).
                   Default is true. -->
              <skipIfNoGitCli>true</skipIfNoGitCli>
              <!-- Name of the Git remote to read the repository URL from. -->
              <remote>origin</remote>
              <!-- Value of the <tag> element. -->
              <tag>HEAD</tag>
              <!-- "ssh" (default) or "https". Format to use for <connection> and
                   <developerConnection>. Always enforced, regardless of whether the Git
                   remote itself is configured with an SSH or HTTPS URL. The browsable <url>
                   is always HTTPS, since an SSH URL cannot be opened in a browser. -->
              <format>ssh</format>
              <!-- "cli" (default, shells out to the git binary) or "jgit", see below. -->
              <provider>cli</provider>
              <!-- Overrides the auto-detected values below, instead of deriving them from
                   the Git remote. All optional, and unset by default. -->
              <connection></connection>
              <developerConnection></developerConnection>
              <url></url>
            </configuration>
          </execution>
        </executions>
      </plugin>
    </plugins>
  </build>
```

### On the command line, without any pom.xml configuration ###

Every configuration option above is also available as a `-Dgit-scm.*` system property, and the
goal can be run directly without adding the plugin to `pom.xml` at all:

```bash
# Check (and fix) pom.xml once, ad-hoc:
mvn se.bjurr.maven:git-scm-maven-plugin:check

# Fail instead of fixing, this one time:
mvn se.bjurr.maven:git-scm-maven-plugin:check -Dgit-scm.failOnMismatch=true

# Use a remote named "upstream" instead of "origin":
mvn se.bjurr.maven:git-scm-maven-plugin:check -Dgit-scm.remote=upstream
```

If the plugin is already declared in `pom.xml` as shown above, the same properties can be used to
override its configuration for a single build, for example:

```bash
mvn validate -Dgit-scm.skip=true
mvn validate -Dgit-scm.failOnMismatch=true
```

## Why would the `<scm>` section ever be wrong? ##

The `<scm>` section is easy to get wrong by hand, and easy to forget to update, for example when a
repository is renamed, moved to a different organisation, or forked. A wrong `<scm>` section is
silently misleading: IDEs, release tooling and Maven Central all trust it. This plugin keeps it
honest by deriving it from the one place that cannot lie about where the code actually lives: the
Git remote the repository is configured to push to.

## Supported Git remote URL formats ##

The Git remote URL, in any of the formats below, is translated into the three usual `<scm>`
elements, following the convention used by GitHub, GitLab, Bitbucket and most self-hosted Git
servers. The `<format>` configuration (`ssh` by default) decides what `<connection>` and
`<developerConnection>` look like, **regardless of which format the remote itself is in**:

| Remote URL                              | `<format>` | `<connection>` and `<developerConnection>`          | `<url>`                       |
| ---------------------------------------- | ---------- | ---------------------------------------------------- | ------------------------------ |
| `https://github.com/org/repo.git`        | `ssh`      | `scm:git:git@github.com:org/repo.git`                 | `https://github.com/org/repo`  |
| `git@github.com:org/repo.git`            | `ssh`      | `scm:git:git@github.com:org/repo.git`                 | `https://github.com/org/repo`  |
| `ssh://git@github.com/org/repo.git`      | `ssh`      | `scm:git:git@github.com:org/repo.git`                 | `https://github.com/org/repo`  |
| `https://github.com/org/repo.git`        | `https`    | `scm:git:https://github.com/org/repo.git`             | `https://github.com/org/repo`  |
| `git@github.com:org/repo.git`            | `https`    | `scm:git:https://github.com/org/repo.git`             | `https://github.com/org/repo`  |

So, for example, a repository that was cloned over HTTPS still ends up with an SSH
`<connection>`/`<developerConnection>` by default, since `<format>` defaults to `ssh`. The
browsable `<url>` is always HTTPS, since an SSH URL cannot be opened in a browser.

An unrecognized remote URL format is used verbatim for every element, rather than guessing wrong
(and `<format>` cannot be applied to it, since the host/path cannot be reliably extracted). The
`<connection>`, `<developerConnection>` and `<url>` values can also be overridden individually,
see the `<configuration>` example above.

## Using JGit instead of the `git` command ##

By default, this plugin shells out to the `git` binary on the `PATH`, since most users already
have it available. No extra dependency is downloaded for this.

If `git` is not available where the build runs, the plugin can instead use
[JGit](https://www.eclipse.org/jgit/) to read the repository, without `git` needing to be
installed. JGit is **not** a dependency of this plugin by default, to keep its footprint small.
Opt in by setting `<provider>jgit</provider>` and adding JGit as an extra `<dependency>` of the
plugin itself:

```xml
  <build>
    <plugins>
      <plugin>
        <groupId>se.bjurr.maven</groupId>
        <artifactId>git-scm-maven-plugin</artifactId>
        <version>X</version>
        <configuration>
          <provider>jgit</provider>
        </configuration>
        <executions>
          <execution>
            <goals>
              <goal>check</goal>
            </goals>
          </execution>
        </executions>
        <dependencies>
          <dependency>
            <groupId>org.eclipse.jgit</groupId>
            <artifactId>org.eclipse.jgit</artifactId>
            <version>Y</version>
          </dependency>
        </dependencies>
      </plugin>
    </plugins>
  </build>
```

If `<provider>jgit</provider>` is set without adding the dependency, the build fails with a clear
message explaining how to fix it, rather than a raw `NoClassDefFoundError`.
