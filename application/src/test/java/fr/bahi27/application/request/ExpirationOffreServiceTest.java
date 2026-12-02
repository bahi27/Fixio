package fr.bahi27.application.request;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.StatutOffre;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ExpirationOffreServiceTest {

  private final FakeOffreRepository offreRepository = new FakeOffreRepository();

  @Test
  void seules_les_offres_en_attente_echues_expirent() {
    Long echue = offreRepository.sauvegarder(offre(1L, Instant.now().minusSeconds(60))).getId();
    Long valable =
        offreRepository.sauvegarder(offre(2L, Instant.now().plus(Duration.ofDays(1)))).getId();
    Offre retiree = offreRepository.sauvegarder(offre(3L, Instant.now().minusSeconds(60)));
    retiree.retirer(Instant.now());
    offreRepository.sauvegarder(retiree);
    ExpirationOffreService service =
        new ExpirationOffreService(offreRepository, new TransactionDirecte());

    int expirees = service.expirerLesOffresEchues();

    assertEquals(1, expirees);
    assertEquals(StatutOffre.EXPIREE, statut(echue));
    assertEquals(StatutOffre.EN_ATTENTE, statut(valable));
    assertEquals(StatutOffre.RETIREE, statut(retiree.getId()));
    assertEquals(0, service.expirerLesOffresEchues());
  }

  @Test
  void une_offre_modifiee_entre_temps_est_ignoree_sans_bloquer_les_autres() {
    Long enConflit = offreRepository.sauvegarder(offre(1L, Instant.now().minusSeconds(60))).getId();
    Long suivante = offreRepository.sauvegarder(offre(2L, Instant.now().minusSeconds(60))).getId();
    FakeOffreRepository enConcurrence =
        new FakeOffreRepository() {
          @Override
          public Offre sauvegarder(Offre offre) {
            if (enConflit.equals(offre.getId())) {
              throw new ConflitDeConcurrenceException("acceptee entre-temps");
            }
            return offreRepository.sauvegarder(offre);
          }

          @Override
          public Optional<Offre> trouverParId(Long id) {
            return offreRepository.trouverParId(id);
          }

          @Override
          public List<Offre> trouverEnAttenteExpirees(Instant maintenant, int limite) {
            return offreRepository.trouverEnAttenteExpirees(maintenant, limite);
          }
        };

    int expirees =
        new ExpirationOffreService(enConcurrence, new TransactionDirecte())
            .expirerLesOffresEchues();

    assertEquals(1, expirees);
    assertEquals(StatutOffre.EN_ATTENTE, statut(enConflit));
    assertEquals(StatutOffre.EXPIREE, statut(suivante));
  }

  private StatutOffre statut(Long offreId) {
    return offreRepository.trouverParId(offreId).orElseThrow().getStatut();
  }

  /** Offre deja enregistree avec la date d'expiration voulue, meme passee. */
  private static Offre offre(Long artisanId, Instant expiration) {
    Instant creation = Instant.now().minus(Duration.ofDays(2));
    return new Offre(
        null,
        9L,
        artisanId,
        1_000L,
        null,
        1.0,
        expiration,
        StatutOffre.EN_ATTENTE,
        creation,
        creation);
  }
}
