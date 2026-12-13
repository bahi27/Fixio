package fr.bahi27.domain.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class SuspensionTest {

  private static final Instant MAINTENANT = Instant.parse("2026-12-13T10:00:00Z");

  private static Utilisateur compte(Role role) {
    return new Utilisateur("Jeanne.Durand@Exemple.fr", "hache", "Durand", "Jeanne", null, role);
  }

  @Test
  void un_compte_actif_est_suspendu_puis_reactive() {
    Utilisateur client = compte(Role.CLIENT);

    client.suspendre(MAINTENANT);
    assertEquals(StatutUtilisateur.SUSPENDU, client.getStatut());
    assertThrows(RegleMetierException.class, () -> client.verifierPeutSeConnecter(MAINTENANT));
    client.reactiver(MAINTENANT.plusSeconds(60));

    assertEquals(StatutUtilisateur.ACTIF, client.getStatut());
    assertEquals(MAINTENANT.plusSeconds(60), client.getModifieLe());
  }

  @Test
  void un_administrateur_n_est_jamais_suspendu() {
    assertThrows(RegleMetierException.class, () -> compte(Role.ADMIN).suspendre(MAINTENANT));
  }

  @Test
  void seuls_les_bons_etats_changent() {
    Utilisateur desactive = compte(Role.ARTISAN);
    desactive.desactiver();
    Utilisateur actif = compte(Role.CLIENT);
    Utilisateur suspendu = compte(Role.CLIENT);
    suspendu.suspendre(MAINTENANT);

    assertThrows(RegleMetierException.class, () -> desactive.suspendre(MAINTENANT));
    assertThrows(RegleMetierException.class, () -> desactive.reactiver(MAINTENANT));
    assertThrows(RegleMetierException.class, () -> actif.reactiver(MAINTENANT));
    assertThrows(RegleMetierException.class, () -> suspendu.suspendre(MAINTENANT));
  }

  @Test
  void l_email_masque_garde_la_premiere_lettre_et_le_domaine() {
    assertEquals("j***@exemple.fr", compte(Role.CLIENT).emailMasque());
  }

  @Test
  void le_filtre_normalise_l_email_et_ignore_les_vides() {
    assertEquals(
        "jeanne@exemple.fr", new FiltreUtilisateurs(null, null, " Jeanne@Exemple.FR ").email());
    assertNull(new FiltreUtilisateurs(Role.CLIENT, null, " ").email());
    assertThrows(
        RegleMetierException.class, () -> new FiltreUtilisateurs(null, null, "sans-arobase"));
  }
}
