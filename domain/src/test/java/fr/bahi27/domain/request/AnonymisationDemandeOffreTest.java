package fr.bahi27.domain.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class AnonymisationDemandeOffreTest {

  private static final Instant MAINTENANT = Instant.parse("2026-06-01T10:00:00Z");
  private static final Instant DANS_UNE_SEMAINE = MAINTENANT.plus(Duration.ofDays(7));

  @Test
  void une_demande_terminee_perd_son_titre_et_sa_description() {
    Demande demande = demande();
    demande.publier(MAINTENANT);
    demande.attribuer(MAINTENANT);
    demande.terminer(MAINTENANT);

    demande.anonymiser(MAINTENANT);

    assertEquals(Demande.TITRE_SUPPRIME, demande.getTitre());
    assertEquals(Demande.CONTENU_SUPPRIME, demande.getDescription());
    assertEquals(StatutDemande.TERMINEE, demande.getStatut());
  }

  @Test
  void une_demande_ouverte_doit_etre_annulee_avant() {
    Demande demande = demande();
    assertThrows(RegleMetierException.class, () -> demande.anonymiser(MAINTENANT));
    demande.publier(MAINTENANT);
    assertThrows(RegleMetierException.class, () -> demande.anonymiser(MAINTENANT));
    demande.annuler(MAINTENANT);

    demande.anonymiser(MAINTENANT);

    assertEquals(Demande.TITRE_SUPPRIME, demande.getTitre());
  }

  @Test
  void une_offre_perd_sa_description_et_garde_son_prix() {
    Offre offre = new Offre(1L, 2L, 100L, "Je passe demain", 1.0, DANS_UNE_SEMAINE, MAINTENANT);

    offre.anonymiser(MAINTENANT);

    assertNull(offre.getDescription());
    assertEquals(100L, offre.getPrixProposeCentimes());
  }

  private static Demande demande() {
    return new Demande(
        42L,
        7L,
        new LieuDemande(8L, "75011", "Paris"),
        "Fuite chez Marie Dupont",
        "Appeler le 0600000000",
        1L,
        2L,
        NiveauUrgence.NORMALE,
        DANS_UNE_SEMAINE,
        MAINTENANT);
  }
}
