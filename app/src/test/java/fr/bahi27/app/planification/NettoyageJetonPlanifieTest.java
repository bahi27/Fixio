package fr.bahi27.app.planification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import fr.bahi27.application.user.NettoyageJetonService;
import fr.bahi27.domain.catalog.InvitationArtisanRepository;
import fr.bahi27.domain.user.Jeton;
import fr.bahi27.domain.user.JetonRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;

/** La tache planifiee ne fait qu'appeler le service d'entretien, a intervalle fixe. */
class NettoyageJetonPlanifieTest {

  private final DepotJetonEnMemoire depot = new DepotJetonEnMemoire();
  private final NettoyageJetonPlanifie tache =
      new NettoyageJetonPlanifie(
          new NettoyageJetonService(depot, mock(InvitationArtisanRepository.class)),
          new ExecutionUnique((nom, bail) -> true));

  @Test
  void efface_les_jetons_perimes_quand_la_tache_s_execute() {
    depot.sauvegarder(
        new Jeton(1L, "empreinte:perime", Instant.now(), Instant.now().minusSeconds(60)));

    tache.nettoyer();

    assertEquals(0, depot.jetons.size());
  }

  @Test
  void la_tache_est_bien_planifiee() throws Exception {
    Scheduled planification =
        NettoyageJetonPlanifie.class.getMethod("declencher").getAnnotation(Scheduled.class);

    assertEquals("${bahi27.jetons.nettoyage-delai-ms:3600000}", planification.fixedDelayString());
  }

  /** Depot minimal : seuls la sauvegarde et la purge des perimes sont utiles ici. */
  private static final class DepotJetonEnMemoire implements JetonRepository {

    private final List<Jeton> jetons = new ArrayList<>();

    @Override
    public Jeton sauvegarder(Jeton jeton) {
      jetons.add(jeton);
      return jeton;
    }

    @Override
    public Optional<Jeton> trouverParEmpreinte(String empreinte) {
      return jetons.stream().filter(jeton -> jeton.getEmpreinte().equals(empreinte)).findFirst();
    }

    @Override
    public void supprimerTousPourUtilisateur(Long utilisateurId) {
      jetons.removeIf(jeton -> jeton.getUtilisateurId().equals(utilisateurId));
    }

    @Override
    public void supprimerParEmpreinte(String empreinte) {
      jetons.removeIf(jeton -> jeton.getEmpreinte().equals(empreinte));
    }

    @Override
    public void supprimerExpires(Instant maintenant) {
      jetons.removeIf(jeton -> !maintenant.isBefore(jeton.getExpireLe()));
    }
  }
}
