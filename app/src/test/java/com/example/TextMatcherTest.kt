package com.example

import com.example.automation.AutomationSettings
import com.example.automation.TextMatcher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextMatcherTest {

  private val defaults = AutomationSettings()

  @Test
  fun matchesFrenchTaskSelectionWithCurlyOrStraightApostrophe() {
    assertTrue(TextMatcher.matchesContains("S’abonner sur Instagram", defaults.kwSelectTask))
    assertTrue(TextMatcher.matchesContains("s'abonner sur instagram", defaults.kwSelectTask))
  }

  @Test
  fun matchesStartAndVerifyAndNextTask() {
    assertTrue(TextMatcher.matchesContains("Commence", defaults.kwStart))
    assertTrue(TextMatcher.matchesContains("Vérifier mon abonnement", defaults.kwVerify))
    assertTrue(TextMatcher.matchesContains("Tâche suivante", defaults.kwNextTask))
    assertTrue(TextMatcher.matchesContains("Tache suivante", defaults.kwNextTask))
  }

  @Test
  fun distinguishesSuivreFromSuivie() {
    assertTrue(
      TextMatcher.isActionableFollowButton("Suivre", defaults.kwFollow, defaults.kwFollowed),
    )
    assertFalse(
      TextMatcher.isActionableFollowButton("Suivi(e)", defaults.kwFollow, defaults.kwFollowed),
    )
    assertTrue(TextMatcher.isFollowedConfirmation("Suivi(e)", defaults.kwFollowed))
    assertTrue(TextMatcher.isFollowedConfirmation("Following", defaults.kwFollowed))
  }

  @Test
  fun matchesOccupiedSpotNotice() {
    assertTrue(
      TextMatcher.matchesContains("Désolé, la place est déjà occupée !", defaults.kwOccupied),
    )
  }
}
