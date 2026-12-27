package fr.bahi27.domain.request;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;

/** Ce que le client decrit et peut modifier tant que sa demande est un brouillon. */
record ContenuDemande(
    Long specialiteId,
    LieuDemande lieu,
    String titre,
    String description,
    Long budgetMinCentimes,
    Long budgetMaxCentimes,
    NiveauUrgence urgence,
    Instant dateInterventionSouhaitee) {

  ContenuDemande {
    exigerPresent(specialiteId, "La specialite est obligatoire");
    exigerPresent(lieu, "Le lieu d'intervention est obligatoire");
    titre = exigerTexte(titre, Demande.LONGUEUR_MAX_TITRE, "Le titre");
    description = exigerTexte(description, Demande.LONGUEUR_MAX_DESCRIPTION, "La description");
    verifierBudget(budgetMinCentimes, budgetMaxCentimes);
    exigerPresent(urgence, "Le niveau d'urgence est obligatoire");
    exigerPresent(dateInterventionSouhaitee, "La date d'intervention souhaitee est obligatoire");
  }

  ContenuDemande avecTextes(String nouveauTitre, String nouvelleDescription) {
    return new ContenuDemande(
        specialiteId,
        lieu,
        nouveauTitre,
        nouvelleDescription,
        budgetMinCentimes,
        budgetMaxCentimes,
        urgence,
        dateInterventionSouhaitee);
  }

  /** Budget facultatif. Le formulaire en donne un seul, envoye en minimum et en maximum. */
  private static void verifierBudget(Long minimum, Long maximum) {
    if (minimum == null && maximum == null) {
      return;
    }
    if (minimum == null || maximum == null) {
      throw new RegleMetierException("Le budget minimum et maximum vont ensemble");
    }
    if (minimum <= 0 || maximum <= 0) {
      throw new RegleMetierException("Le budget doit etre strictement positif");
    }
    if (minimum > maximum) {
      throw new RegleMetierException("Le budget minimum ne peut pas depasser le budget maximum");
    }
  }

  private static String exigerTexte(String texte, int longueurMax, String nomChamp) {
    if (texte == null || texte.isBlank()) {
      throw new RegleMetierException(nomChamp + " est obligatoire");
    }
    String texteNettoye = texte.trim();
    if (texteNettoye.length() > longueurMax) {
      throw new RegleMetierException(
          nomChamp + " ne peut pas depasser " + longueurMax + " caracteres");
    }
    return texteNettoye;
  }

  private static void exigerPresent(Object valeur, String message) {
    if (valeur == null) {
      throw new RegleMetierException(message);
    }
  }
}
