package se.bjurr.maven.gitscm;

import java.util.ArrayList;
import java.util.List;

/**
 * The four elements of a Maven {@code <scm>} section that this plugin manages. A {@code null} field
 * means the element is not present.
 */
public record ScmValues(String connection, String developerConnection, String tag, String url) {

  ScmValues withConnection(final String newConnection) {
    return new ScmValues(newConnection, this.developerConnection, this.tag, this.url);
  }

  ScmValues withDeveloperConnection(final String newDeveloperConnection) {
    return new ScmValues(this.connection, newDeveloperConnection, this.tag, this.url);
  }

  ScmValues withUrl(final String newUrl) {
    return new ScmValues(this.connection, this.developerConnection, this.tag, newUrl);
  }

  /**
   * Compares this (expected) set of values against {@code actual}, returning one human readable
   * line per field that differs. An empty list means they are equivalent.
   */
  List<String> diff(final ScmValues actual) {
    final List<String> lines = new ArrayList<>();
    this.diffField(lines, "connection", this.connection, actual.connection);
    this.diffField(
        lines, "developerConnection", this.developerConnection, actual.developerConnection);
    this.diffField(lines, "tag", this.tag, actual.tag);
    this.diffField(lines, "url", this.url, actual.url);
    return lines;
  }

  private void diffField(
      final List<String> lines, final String name, final String expected, final String actual) {
    final String expectedValue = expected == null ? "" : expected;
    final String actualValue = actual == null ? "" : actual;
    if (!expectedValue.equals(actualValue)) {
      lines.add(
          name
              + ":"
              + "\n    expected: "
              + (expected == null ? "<not set>" : expected)
              + "\n    actual:   "
              + (actual == null ? "<not set>" : actual));
    }
  }
}
