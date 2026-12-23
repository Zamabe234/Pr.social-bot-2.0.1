package com.example.automation

enum class TaskStep(
  val stepNumber: Int,
  val shortTitle: String,
  val description: String,
  val environmentLabel: String,
) {
  IDLE(
    stepNumber = 0,
    shortTitle = "En veille",
    description = "Prêt à exécuter la séquence turboabonnes.com",
    environmentLabel = "TurboBot",
  ),
  STEP_1_SELECT_IG_FOLLOW(
    stepNumber = 1,
    shortTitle = "S’abonner sur Instagram",
    description = "Clique sur « s’abonner sur Instagram » dans la liste des tâches.",
    environmentLabel = "Chrome",
  ),
  STEP_2_CLICK_START(
    stepNumber = 2,
    shortTitle = "Cliquer sur « Commence »",
    description = "Valide le lancement de la tâche sur turboabonnes.com.",
    environmentLabel = "Chrome",
  ),
  STEP_3_OPEN_INSTAGRAM(
    stepNumber = 3,
    shortTitle = "Accès à la page Instagram",
    description = "Attend l’ouverture du profil Instagram cible.",
    environmentLabel = "Transition",
  ),
  STEP_4_FOLLOW_AND_RETURN(
    stepNumber = 4,
    shortTitle = "Suivre → suivi(e) → Chrome",
    description = "Clique sur « Suivre », confirme « suivi(e) » puis bascule vers Chrome.",
    environmentLabel = "Instagram",
  ),
  STEP_5_VERIFY_FOLLOW(
    stepNumber = 5,
    shortTitle = "Vérifier mon abonnement",
    description = "Clique sur « vérifier mon abonnement » sur turboabonnes.com.",
    environmentLabel = "Chrome",
  ),
  STEP_6_WAIT_NEXT_TASK(
    stepNumber = 6,
    shortTitle = "Attente 5s → tâche suivante",
    description = "Patiente le délai configuré puis clique sur « tâche suivante ».",
    environmentLabel = "Chrome",
  );

  companion object {
    val pipelineSteps: List<TaskStep> = listOf(
      STEP_1_SELECT_IG_FOLLOW,
      STEP_2_CLICK_START,
      STEP_3_OPEN_INSTAGRAM,
      STEP_4_FOLLOW_AND_RETURN,
      STEP_5_VERIFY_FOLLOW,
      STEP_6_WAIT_NEXT_TASK,
    )
  }
}
