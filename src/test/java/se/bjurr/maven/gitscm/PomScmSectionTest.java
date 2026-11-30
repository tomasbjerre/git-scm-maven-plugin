package se.bjurr.maven.gitscm;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PomScmSectionTest {

  private static final ScmValues VALUES =
      new ScmValues(
          "scm:git:https://github.com/a/b.git",
          "scm:git:git@github.com:a/b.git",
          "HEAD",
          "https://github.com/a/b");

  @Test
  void readsExistingScmSection() {
    final String pom =
        """
        <project>
          <scm>
            <connection>scm:git:https://github.com/a/b.git</connection>
            <developerConnection>scm:git:git@github.com:a/b.git</developerConnection>
            <tag>HEAD</tag>
            <url>https://github.com/a/b</url>
          </scm>
        </project>
        """;

    final ScmValues actual = PomScmSection.read(pom);

    assertThat(actual).isEqualTo(VALUES);
  }

  @Test
  void existsIsFalseWhenNoScmSection() {
    final String pom =
        """
        <project>
          <artifactId>x</artifactId>
        </project>
        """;

    assertThat(PomScmSection.exists(pom)).isFalse();
  }

  @Test
  void existsIsTrueForAnEmptyScmSection() {
    final String pom =
        """
        <project>
          <scm></scm>
        </project>
        """;

    assertThat(PomScmSection.exists(pom)).isTrue();
  }

  @Test
  void existsIsTrueWhenScmSectionIsPresent() {
    final String pom =
        """
        <project>
          <scm>
            <url>https://github.com/a/b</url>
          </scm>
        </project>
        """;

    assertThat(PomScmSection.exists(pom)).isTrue();
  }

  @Test
  void readReturnsNullFieldsWhenNoScmSectionExists() {
    final String pom =
        """
        <project>
          <artifactId>x</artifactId>
        </project>
        """;

    final ScmValues actual = PomScmSection.read(pom);

    assertThat(actual.connection()).isNull();
    assertThat(actual.developerConnection()).isNull();
    assertThat(actual.tag()).isNull();
    assertThat(actual.url()).isNull();
  }

  @Test
  void insertsScmSectionAfterUrlWhenMissing() {
    final String pom =
        """
        <project>
          <artifactId>x</artifactId>
          <url>https://example.com</url>
          <properties>
          </properties>
        </project>
        """;

    final String updated = PomScmSection.write(pom, VALUES);

    assertThat(updated)
        .isEqualTo(
            """
            <project>
              <artifactId>x</artifactId>
              <url>https://example.com</url>
              <scm>
                <connection>scm:git:https://github.com/a/b.git</connection>
                <developerConnection>scm:git:git@github.com:a/b.git</developerConnection>
                <tag>HEAD</tag>
                <url>https://github.com/a/b</url>
              </scm>
              <properties>
              </properties>
            </project>
            """);
    assertThat(PomScmSection.read(updated)).isEqualTo(VALUES);
  }

  @Test
  void insertsScmSectionAfterProjectTagWhenNoAnchorsExist() {
    final String pom =
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
        </project>
        """;

    final String updated = PomScmSection.write(pom, VALUES);

    assertThat(PomScmSection.read(updated)).isEqualTo(VALUES);
    assertThat(updated)
        .startsWith(
            """
            <project xmlns="http://maven.apache.org/POM/4.0.0">
              <scm>
            """);
  }

  @Test
  void replacesExistingScmSectionButKeepsRestOfFile() {
    final String pom =
        """
        <project>
          <!-- a comment above -->
          <scm>
            <connection>scm:git:https://old/old.git</connection>
            <url>https://old</url>
          </scm>
          <!-- a comment below -->
        </project>
        """;

    final String updated = PomScmSection.write(pom, VALUES);

    assertThat(updated).contains("<!-- a comment above -->");
    assertThat(updated).contains("<!-- a comment below -->");
    assertThat(updated).doesNotContain("old.git");
    assertThat(PomScmSection.read(updated)).isEqualTo(VALUES);
  }

  @Test
  void preservesIndentationOfFourSpacePoms() {
    final String pom =
        """
        <project>
            <artifactId>x</artifactId>
            <url>https://example.com</url>
        </project>
        """;

    final String updated = PomScmSection.write(pom, VALUES);

    assertThat(updated).contains("    <scm>\n      <connection>");
  }

  @Test
  void writingTheSameValuesTwiceIsIdempotent() {
    final String pom =
        """
        <project>
          <artifactId>x</artifactId>
        </project>
        """;

    final String once = PomScmSection.write(pom, VALUES);
    final String twice = PomScmSection.write(once, VALUES);

    assertThat(twice).isEqualTo(once);
  }
}
