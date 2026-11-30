package se.bjurr.maven.gitscm;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ScmValuesTest {

  @Test
  void diffIsEmptyWhenEqual() {
    final ScmValues values = new ScmValues("c", "d", "HEAD", "u");

    assertThat(values.diff(values)).isEmpty();
  }

  @Test
  void diffReportsOnlyFieldsThatDiffer() {
    final ScmValues expected = new ScmValues("c", "d", "HEAD", "u");
    final ScmValues actual = new ScmValues("c", "different", "HEAD", "u");

    assertThat(expected.diff(actual)).hasSize(1);
    assertThat(expected.diff(actual).get(0)).contains("developerConnection");
  }

  @Test
  void diffTreatsMissingElementAsDifferentFromAnyValue() {
    final ScmValues expected = new ScmValues("c", "d", "HEAD", "u");
    final ScmValues actual = new ScmValues(null, "d", "HEAD", "u");

    assertThat(expected.diff(actual)).hasSize(1);
    assertThat(expected.diff(actual).get(0)).contains("<not set>");
  }
}
