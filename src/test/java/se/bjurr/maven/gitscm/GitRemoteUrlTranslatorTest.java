package se.bjurr.maven.gitscm;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GitRemoteUrlTranslatorTest {

  @Test
  void translatesHttpsUrl() {
    final ScmValues scm =
        GitRemoteUrlTranslator.fromRemoteUrl(
            "https://github.com/tomasbjerre/git-scm-maven-plugin.git", "HEAD");

    assertThat(scm.connection())
        .isEqualTo("scm:git:https://github.com/tomasbjerre/git-scm-maven-plugin.git");
    assertThat(scm.developerConnection())
        .isEqualTo("scm:git:git@github.com:tomasbjerre/git-scm-maven-plugin.git");
    assertThat(scm.tag()).isEqualTo("HEAD");
    assertThat(scm.url()).isEqualTo("https://github.com/tomasbjerre/git-scm-maven-plugin");
  }

  @Test
  void translatesHttpsUrlWithoutDotGitSuffix() {
    final ScmValues scm =
        GitRemoteUrlTranslator.fromRemoteUrl(
            "https://github.com/tomasbjerre/git-scm-maven-plugin", "HEAD");

    assertThat(scm.url()).isEqualTo("https://github.com/tomasbjerre/git-scm-maven-plugin");
    assertThat(scm.connection())
        .isEqualTo("scm:git:https://github.com/tomasbjerre/git-scm-maven-plugin.git");
  }

  @Test
  void translatesScpLikeSshUrl() {
    final ScmValues scm =
        GitRemoteUrlTranslator.fromRemoteUrl(
            "git@github.com:tomasbjerre/git-scm-maven-plugin.git", "HEAD");

    assertThat(scm.connection())
        .isEqualTo("scm:git:https://github.com/tomasbjerre/git-scm-maven-plugin.git");
    assertThat(scm.developerConnection())
        .isEqualTo("scm:git:git@github.com:tomasbjerre/git-scm-maven-plugin.git");
    assertThat(scm.url()).isEqualTo("https://github.com/tomasbjerre/git-scm-maven-plugin");
  }

  @Test
  void translatesExplicitSshUrl() {
    final ScmValues scm =
        GitRemoteUrlTranslator.fromRemoteUrl(
            "ssh://git@github.com/tomasbjerre/git-scm-maven-plugin.git", "HEAD");

    assertThat(scm.developerConnection())
        .isEqualTo("scm:git:git@github.com:tomasbjerre/git-scm-maven-plugin.git");
    assertThat(scm.url()).isEqualTo("https://github.com/tomasbjerre/git-scm-maven-plugin");
  }

  @Test
  void usesConfiguredTag() {
    final ScmValues scm = GitRemoteUrlTranslator.fromRemoteUrl("git@github.com:a/b.git", "my-tag");

    assertThat(scm.tag()).isEqualTo("my-tag");
  }

  @Test
  void handlesSelfHostedServers() {
    final ScmValues scm =
        GitRemoteUrlTranslator.fromRemoteUrl("git@gitlab.example.com:group/sub/repo.git", "HEAD");

    assertThat(scm.connection()).isEqualTo("scm:git:https://gitlab.example.com/group/sub/repo.git");
    assertThat(scm.developerConnection())
        .isEqualTo("scm:git:git@gitlab.example.com:group/sub/repo.git");
    assertThat(scm.url()).isEqualTo("https://gitlab.example.com/group/sub/repo");
  }

  @Test
  void fallsBackToVerbatimUrlForUnrecognizedFormat() {
    final ScmValues scm = GitRemoteUrlTranslator.fromRemoteUrl("file:///tmp/some-repo.git", "HEAD");

    assertThat(scm.connection()).isEqualTo("scm:git:file:///tmp/some-repo.git");
    assertThat(scm.developerConnection()).isEqualTo("scm:git:file:///tmp/some-repo.git");
    assertThat(scm.url()).isEqualTo("file:///tmp/some-repo");
  }
}
