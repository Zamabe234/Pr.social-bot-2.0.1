package com.example.automation

import java.text.Normalizer

object TextMatcher {
  private val diacriticsRegex = Regex("\\p{Mn}+")

  fun normalize(raw: String): String {
    if (raw.isBlank()) return ""
    val unifiedQuotes = raw
      .replace('’', '\'')
      .replace('‘', '\'')
      .replace('`', '\'')
      .replace('\u00A0', ' ')
      .trim()
      .lowercase()
    val decomposed = Normalizer.normalize(unifiedQuotes, Normalizer.Form.NFD)
    return diacriticsRegex.replace(decomposed, "").replace(Regex("\\s+"), " ")
  }

  fun parsePatterns(pipeSeparated: String): List<String> {
    return pipeSeparated
      .split("|")
      .map { normalize(it) }
      .filter { it.isNotEmpty() }
      .distinct()
  }

  fun matchesContains(candidate: String?, pipeSeparatedPatterns: String): Boolean {
    if (candidate.isNullOrBlank()) return false
    val normCandidate = normalize(candidate)
    if (normCandidate.isEmpty()) return false
    val patterns = parsePatterns(pipeSeparatedPatterns)
    return patterns.any { pattern -> normCandidate.contains(pattern) }
  }

  fun matchesExactOrButton(candidate: String?, pipeSeparatedPatterns: String): Boolean {
    if (candidate.isNullOrBlank()) return false
    val normCandidate = normalize(candidate)
    if (normCandidate.isEmpty()) return false
    val patterns = parsePatterns(pipeSeparatedPatterns)
    return patterns.any { pattern ->
      normCandidate == pattern ||
        normCandidate.startsWith("$pattern ") ||
        normCandidate.endsWith(" $pattern")
    }
  }

  /**
   * Ensures we click "Suivre" / "Follow" and NOT "Suivi(e)" / "Following" / "Abonné".
   */
  fun isActionableFollowButton(
    candidate: String?,
    followPatterns: String,
    followedPatterns: String,
  ): Boolean {
    if (candidate.isNullOrBlank()) return false
    if (isFollowedConfirmation(candidate, followedPatterns)) return false
    val norm = normalize(candidate)
    // Reject obvious profile bio/header text or long descriptions
    if (norm.length > 32) return false
    return matchesExactOrButton(norm, followPatterns)
  }

  fun isFollowedConfirmation(candidate: String?, followedPatterns: String): Boolean {
    if (candidate.isNullOrBlank()) return false
    val norm = normalize(candidate)
    if (norm.length > 36) return false
    val patterns = parsePatterns(followedPatterns)
    return patterns.any { pattern ->
      norm == pattern ||
        norm.startsWith("$pattern ") ||
        norm.contains("suivi(e)") ||
        norm == "suivi" ||
        norm == "suivie" ||
        norm == "following" ||
        norm == "requested"
    }
  }
}
