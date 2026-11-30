package se.bjurr.maven.gitscm;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads and rewrites the top-level {@code <scm>} element of a pom.xml file as plain text, leaving
 * the rest of the file untouched (including formatting and comments outside of the {@code <scm>}
 * block itself).
 *
 * <p>Only the first {@code <scm>} element found in the file is considered. This is the top-level
 * one in any normally structured pom.xml, since Maven does not allow nesting {@code <scm>} elements
 * inside each other.
 */
final class PomScmSection {

  private static final Pattern SCM_BLOCK =
      Pattern.compile("([ \\t]*)<scm>(.*?)</scm>", Pattern.DOTALL);

  // Candidate elements to insert the new <scm> block after, in order of preference, when the
  // pom.xml does not have one already. These mirror the element order of the POM 4.0.0 schema,
  // latest-valid-position first, so <scm> ends up as close as possible to its correct slot
  // regardless of which of these optional elements the pom.xml actually has.
  private static final String[] INSERT_AFTER_ANCHORS = {
    "url", "inceptionYear", "description", "name", "packaging", "version", "artifactId"
  };

  private PomScmSection() {}

  /** Returns {@code true} if the pom.xml text has a top-level {@code <scm>} element at all. */
  static boolean exists(final String pomXml) {
    return SCM_BLOCK.matcher(pomXml).find();
  }

  static ScmValues read(final String pomXml) {
    final Matcher matcher = SCM_BLOCK.matcher(pomXml);
    if (!matcher.find()) {
      return new ScmValues(null, null, null, null);
    }
    final String inner = matcher.group(2);
    return new ScmValues(
        readElement(inner, "connection"),
        readElement(inner, "developerConnection"),
        readElement(inner, "tag"),
        readElement(inner, "url"));
  }

  static String write(final String pomXml, final ScmValues values) {
    final String newline = pomXml.contains("\r\n") ? "\r\n" : "\n";
    final Matcher blockMatcher = SCM_BLOCK.matcher(pomXml);
    if (blockMatcher.find()) {
      final String indent = blockMatcher.group(1);
      final String block = buildBlock(indent, newline, values);
      return pomXml.substring(0, blockMatcher.start())
          + block
          + pomXml.substring(blockMatcher.end());
    }
    return insertBlock(pomXml, newline, values);
  }

  private static String readElement(final String xml, final String tagName) {
    final Pattern pattern =
        Pattern.compile("<" + tagName + ">(.*?)</" + tagName + ">", Pattern.DOTALL);
    final Matcher matcher = pattern.matcher(xml);
    if (!matcher.find()) {
      return null;
    }
    return unescape(matcher.group(1).trim());
  }

  private static String insertBlock(
      final String pomXml, final String newline, final ScmValues values) {
    for (final String anchor : INSERT_AFTER_ANCHORS) {
      final Pattern pattern =
          Pattern.compile("([ \\t]*)<" + anchor + ">.*?</" + anchor + ">", Pattern.DOTALL);
      final Matcher matcher = pattern.matcher(pomXml);
      if (matcher.find()) {
        final String indent = matcher.group(1);
        final String block = buildBlock(indent, newline, values);
        final int insertPos = matcher.end();
        return pomXml.substring(0, insertPos) + newline + block + pomXml.substring(insertPos);
      }
    }
    final Matcher projectOpenTag = Pattern.compile("<project[^>]*>").matcher(pomXml);
    if (projectOpenTag.find()) {
      final String block = buildBlock("  ", newline, values);
      final int insertPos = projectOpenTag.end();
      return pomXml.substring(0, insertPos) + newline + block + pomXml.substring(insertPos);
    }
    throw new IllegalStateException("Could not find a <project> element to insert <scm> into.");
  }

  private static String buildBlock(
      final String indent, final String newline, final ScmValues values) {
    final String childIndent = indent + "  ";
    final StringBuilder block = new StringBuilder();
    block.append(indent).append("<scm>").append(newline);
    appendElement(block, childIndent, newline, "connection", values.connection());
    appendElement(block, childIndent, newline, "developerConnection", values.developerConnection());
    appendElement(block, childIndent, newline, "tag", values.tag());
    appendElement(block, childIndent, newline, "url", values.url());
    block.append(indent).append("</scm>");
    return block.toString();
  }

  private static void appendElement(
      final StringBuilder block,
      final String indent,
      final String newline,
      final String tag,
      final String value) {
    if (value == null) {
      return;
    }
    block
        .append(indent)
        .append('<')
        .append(tag)
        .append('>')
        .append(escape(value))
        .append("</")
        .append(tag)
        .append('>')
        .append(newline);
  }

  private static String escape(final String value) {
    return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }

  private static String unescape(final String value) {
    return value.replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&");
  }
}
