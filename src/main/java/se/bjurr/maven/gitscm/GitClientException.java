package se.bjurr.maven.gitscm;

/** Thrown when a {@link GitClient} cannot complete a lookup. */
public class GitClientException extends Exception {

  public GitClientException(final String message) {
    super(message);
  }

  public GitClientException(final String message, final Throwable cause) {
    super(message, cause);
  }
}
