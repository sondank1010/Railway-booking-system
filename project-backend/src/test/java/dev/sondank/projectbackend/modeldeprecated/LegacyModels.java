package dev.sondank.projectbackend.modeldeprecated;

/**
 * Archive marker for the pre-association entity models.
 *
 * The previous entity source is preserved in Git history. This package is
 * intentionally kept outside the production model package so it cannot be
 * discovered as an active JPA model.
 */
@Deprecated
public final class LegacyModels {
  private LegacyModels() {
  }
}
