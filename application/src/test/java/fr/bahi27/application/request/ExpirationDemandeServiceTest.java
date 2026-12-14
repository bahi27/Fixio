package fr.bahi27.application.request;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.LieuDemande;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.StatutDemande;
import fr.bahi27.domain.request.StatutOffre;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ExpirationDemandeServiceTest {

  private static final Duration INACTIVITE = Duration.ofDays(60);
  private static final Instant MAINTENANT = Instant.now();

  private final FakeDemandeRepository demandes = new FakeDemandeRepository();
  private final FakeOffreRepository offres = new FakeOffreRepository();
  private final ExpirationDemandeService service =
      new ExpirationDemandeService(demandes, offres, new TransactionDirecte(), INACTIVITE);

  @Test
  void date_passee_ou_inactivite_expirent_les_offres_en_attente_sont_refusees() {
    Long datePassee = publiee(MAINTENANT.minus(Duration.ofDays(1)), MAINTENANT);
    Long inactive =
        publiee(MAINTENANT.plus(Duration.ofDays(30)), MAINTENANT.minus(Duration.ofDays(61)));
    Long active =
        publiee(MAINTENANT.plus(Duration.ofDays(3)), MAINTENANT.minus(Duration.ofDays(5)));
    Long offre = offres.sauvegarder(offre(datePassee)).getId();

    assertEquals(2, service.expirerLesDemandesAnciennes());

    assertEquals(StatutDemande.ANNULEE, statut(datePassee));
    assertEquals(StatutDemande.ANNULEE, statut(inactive));
    assertEquals(StatutDemande.PUBLIEE, statut(active));
    assertEquals(StatutOffre.REFUSEE, offres.trouverParId(offre).orElseThrow().getStatut());
    assertEquals(0, service.expirerLesDemandesAnciennes());
  }

  @Test
  void seules_les_demandes_publiees_expirent() {
    Long brouillon =
        demandes
            .sauvegarder(
                demande(
                    StatutDemande.BROUILLON,
                    MAINTENANT.minusSeconds(60),
                    MAINTENANT.minus(INACTIVITE.multipliedBy(2))))
            .getId();
    Long attribuee =
        demandes
            .sauvegarder(demande(StatutDemande.ATTRIBUEE, MAINTENANT.minusSeconds(60), MAINTENANT))
            .getId();

    assertEquals(0, service.expirerLesDemandesAnciennes());
    assertEquals(StatutDemande.BROUILLON, statut(brouillon));
    assertEquals(StatutDemande.ATTRIBUEE, statut(attribuee));
  }

  @Test
  void une_demande_modifiee_entre_temps_est_laissee_sans_bloquer_les_autres() {
    Long enConflit = publiee(MAINTENANT.minusSeconds(60), MAINTENANT);
    Long suivante = publiee(MAINTENANT.minusSeconds(60), MAINTENANT);
    FakeDemandeRepository enConcurrence =
        new FakeDemandeRepository() {
          @Override
          public Demande sauvegarder(Demande demande) {
            if (enConflit.equals(demande.getId())) {
              throw new ConflitDeConcurrenceException("acceptee entre-temps");
            }
            return demandes.sauvegarder(demande);
          }

          @Override
          public java.util.Optional<Demande> trouverParId(Long id) {
            return demandes.trouverParId(id);
          }

          @Override
          public java.util.List<Long> trouverIdsAExpirer(Instant m, Instant d, int limite) {
            return demandes.trouverIdsAExpirer(m, d, limite);
          }
        };

    int expirees =
        new ExpirationDemandeService(enConcurrence, offres, new TransactionDirecte(), INACTIVITE)
            .expirerLesDemandesAnciennes();

    assertEquals(1, expirees);
    assertEquals(StatutDemande.PUBLIEE, statut(enConflit));
    assertEquals(StatutDemande.ANNULEE, statut(suivante));
  }

  private Long publiee(Instant dateSouhaitee, Instant modifieLe) {
    return demandes.sauvegarder(demande(StatutDemande.PUBLIEE, dateSouhaitee, modifieLe)).getId();
  }

  private StatutDemande statut(Long id) {
    return demandes.trouverParId(id).orElseThrow().getStatut();
  }

  private static Demande demande(StatutDemande statut, Instant dateSouhaitee, Instant modifieLe) {
    return new Demande(
        null,
        7L,
        1L,
        new LieuDemande(3L, "69001", "Lyon"),
        "Fuite",
        "Sous l'evier",
        10_000L,
        20_000L,
        NiveauUrgence.NORMALE,
        dateSouhaitee,
        statut,
        modifieLe.minus(Duration.ofDays(1)),
        modifieLe);
  }

  private static Offre offre(Long demandeId) {
    Instant creation = MAINTENANT.minus(Duration.ofDays(2));
    return new Offre(
        null,
        demandeId,
        5L,
        1_000L,
        null,
        1.0,
        MAINTENANT.plus(Duration.ofDays(5)),
        StatutOffre.EN_ATTENTE,
        creation,
        creation);
  }
}
