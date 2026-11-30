package se.bjurr.maven.gitscm;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GitRemoteUrlTranslatorTest {

  @Test
  void sshFormatIsUsedForAnHttpsRemote() {
    final ScmValues scm =
        GitRemoteUrlTranslator.fromRemoteUrl(
            "https://github.com/tomasbjerre/git-scm-maven-plugin.git", "HEAD", "ssh");

    assertThat(scm.connection())
        .isEqualTo("scm:git:git@github.com:tomasbjerre/git-scm-maven-plugin.git");
    assertThat(scm.developerConnection())
        .isEqualTo("scm:git:git@github.com:tomasbjerre/git-scm-maven-plugin.git");
    assertThat(scm.tag()).isEqualTo("HEAD");
    assertThat(scm.url()).isEqualTo("https://github.com/tomasbjerre/git-scm-maven-plugin");
  }

  @Test
  void httpsFormatIsUsedForAnSshRemote() {
    final ScmValues scm =
        GitRemoteUrlTranslator.fromRemoteUrl(
            "git@github.com:tomasbjerre/git-scm-maven-plugin.git", "HEAD", "https");

    assertThat(scm.connection())
        .isEqualTo("scm:git:https://github.com/tomasbjerre/git-scm-maven-plugin.git");
    assertThat(scm.developerConnection())
        .isEqualTo("scm:git:https://github.com/tomasbjerre/git-scm-maven-plugin.git");
    assertThat(scm.url()).isEqualTo("https://github.com/tomasbjerre/git-scm-maven-plugin");
  }

  @Test
  void formatIsCaseInsensitive() {
    final ScmValues scm =
        GitRemoteUrlTranslator.fromRemoteUrl("git@github.com:a/b.git", "HEAD", "HTTPS");

    assertThat(scm.connection()).isEqualTo("scm:git:https://github.com/a/b.git");
  }

  @Test
  void urlIsAlwaysHttpsRegardlessOfFormat() {
    final ScmValues sshFormatted =
        GitRemoteUrlTranslator.fromRemoteUrl("https://github.com/a/b.git", "HEAD", "ssh");
    final ScmValues httpsFormatted =
        GitRemoteUrlTranslator.fromRemoteUrl("git@github.com:a/b.git", "HEAD", "https");

    assertThat(sshFormatted.url()).isEqualTo("https://github.com/a/b");
    assertThat(httpsFormatted.url()).isEqualTo("https://github.com/a/b");
  }

  @Test
  void translatesExplicitSshSchemeUrl() {
    final ScmValues scm =
        GitRemoteUrlTranslator.fromRemoteUrl(
            "ssh://git@github.com/tomasbjerre/git-scm-maven-plugin.git", "HEAD", "ssh");

    assertThat(scm.connection())
        .isEqualTo("scm:git:git@github.com:tomasbjerre/git-scm-maven-plugin.git");
    assertThat(scm.url()).isEqualTo("https://github.com/tomasbjerre/git-scm-maven-plugin");
  }

  @Test
  void usesConfiguredTag() {
    final ScmValues scm =
        GitRemoteUrlTranslator.fromRemoteUrl("git@github.com:a/b.git", "my-tag", "ssh");

    assertThat(scm.tag()).isEqualTo("my-tag");
  }

  @Test
  void handlesSelfHostedServers() {
    final ScmValues scm =
        GitRemoteUrlTranslator.fromRemoteUrl(
            "git@gitlab.example.com:group/sub/repo.git", "HEAD", "https");

    assertThat(scm.connection()).isEqualTo("scm:git:https://gitlab.example.com/group/sub/repo.git");
    assertThat(scm.developerConnection())
        .isEqualTo("scm:git:https://gitlab.example.com/group/sub/repo.git");
    assertThat(scm.url()).isEqualTo("https://gitlab.example.com/group/sub/repo");
  }

  @Test
  void fallsBackToVerbatimUrlForUnrecognizedFormat() {
    final ScmValues scm =
        GitRemoteUrlTranslator.fromRemoteUrl("file:///tmp/some-repo.git", "HEAD", "ssh");

    assertThat(scm.connection()).isEqualTo("scm:git:file:///tmp/some-repo.git");
    assertThat(scm.developerConnection()).isEqualTo("scm:git:file:///tmp/some-repo.git");
    assertThat(scm.url()).isEqualTo("file:///tmp/some-repo");
  }

  @Test
  void isValidFormatAcceptsOnlySshAndHttps() {
    assertThat(GitRemoteUrlTranslator.isValidFormat("ssh")).isTrue();
    assertThat(GitRemoteUrlTranslator.isValidFormat("HTTPS")).isTrue();
    assertThat(GitRemoteUrlTranslator.isValidFormat("git")).isFalse();
    assertThat(GitRemoteUrlTranslator.isValidFormat(null)).isFalse();
  }
}
