package fr.bahi27.application.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.catalog.FakeInvitationArtisanRepository;
import fr.bahi27.domain.user.Jeton;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class NettoyageJetonServiceTest {

  private FakeJetonRepository jetonRepository;
  private NettoyageJetonService nettoyageJetonService;

  @BeforeEach
  void preparer() {
    jetonRepository = new FakeJetonRepository();
    nettoyageJetonService =
        new NettoyageJetonService(jetonRepository, new FakeInvitationArtisanRepository());
  }

  @Test
  void supprime_les_jetons_perimes_et_garde_les_valides() {
    jetonRepository.sauvegarder(
        new Jeton(
            1L,
            "empreinte:perime",
            Instant.now().minusSeconds(7200),
            Instant.now().minusSeconds(60)));
    jetonRepository.sauvegarder(
        new Jeton(1L, "empreinte:valide", Instant.now(), Instant.now().plusSeconds(3600)));

    nettoyageJetonService.supprimerExpires();

    assertTrue(jetonRepository.trouverParEmpreinte("empreinte:perime").isEmpty());
    assertTrue(jetonRepository.trouverParEmpreinte("empreinte:valide").isPresent());
    assertEquals(1, jetonRepository.taille());
  }

  @Test
  void ne_touche_a_rien_quand_tout_est_valide() {
    jetonRepository.sauvegarder(
        new Jeton(1L, "empreinte:valide", Instant.now(), Instant.now().plusSeconds(3600)));

    nettoyageJetonService.supprimerExpires();

    assertEquals(1, jetonRepository.taille());
  }
}
