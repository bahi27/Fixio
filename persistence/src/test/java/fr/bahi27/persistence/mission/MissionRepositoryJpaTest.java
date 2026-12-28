package fr.bahi27.persistence.mission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.mission.AdresseIntervention;
import fr.bahi27.domain.mission.FiltreMissions;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.mission.StatutMission;
import fr.bahi27.persistence.PersistenceTestConfiguration;
import fr.bahi27.persistence.common.TransactionSpring;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(classes = PersistenceTestConfiguration.class)
@Testcontainers
class MissionRepositoryJpaTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  private static final Instant MAINTENANT = Instant.now().truncatedTo(ChronoUnit.MICROS);
  private static final Instant DEMAIN = MAINTENANT.plus(1, ChronoUnit.DAYS);
  private static final AdresseIntervention ADRESSE =
      new AdresseIntervention("12 rue des Lilas", "75011", "Paris", "France");

  @Autowired private MissionRepositoryJpa repository;
  @Autowired private TransactionSpring transaction;
  @Autowired private PlatformTransactionManager gestionnaireTransactions;
  @Autowired private JdbcTemplate jdbcTemplate;

  private OffresDeTest offres;
  private Long client;
  private Long artisan;

  @BeforeEach
  void preparer() {
    offres = new OffresDeTest(jdbcTemplate);
    offres.viderLesTables();
    client = offres.creerUtilisateur("CLIENT");
    artisan = offres.creerArtisan();
  }

  @Test
  void sauvegarderPuisRelireDonneLaMemeMission() {
    Long offreId = offres.creerOffre(client, artisan);
    Mission mission = new Mission(offreId, 45_000L, ADRESSE, MAINTENANT);
    mission.planifier(DEMAIN, MAINTENANT);
    Mission enCours = repository.sauvegarder(mission);
    enCours.demarrer(MAINTENANT.plusSeconds(1));
    repository.sauvegarder(enCours);
    enCours.terminer(MAINTENANT.plusSeconds(2));
    repository.sauvegarder(enCours);

    Mission relue = repository.trouverParId(enCours.getId()).orElseThrow();

    assertThat(relue.getOffreId()).isEqualTo(offreId);
    assertThat(relue.getPrixFinalCentimes()).isEqualTo(45_000L);
    assertThat(relue.getAdresse()).isEqualTo(ADRESSE);
    assertThat(relue.getDatePlanifiee()).isEqualTo(DEMAIN);
    assertThat(relue.getDateDebut()).isEqualTo(MAINTENANT.plusSeconds(1));
    assertThat(relue.getDateFin()).isEqualTo(MAINTENANT.plusSeconds(2));
    assertThat(relue.getStatut()).isEqualTo(StatutMission.TERMINEE);
    assertThat(relue.getCreeLe()).isEqualTo(MAINTENANT);
    assertThat(relue.getModifieLe()).isEqualTo(MAINTENANT.plusSeconds(2));
    assertThat(repository.trouverParOffre(offreId)).map(Mission::getId).contains(relue.getId());
    assertThat(repository.trouverParOffre(-1L)).isEmpty();
  }

  @Test
  void lesDeclarationsDePaiementDirectSontRelues() {
    Mission mission = repository.sauvegarder(mission(offres.creerOffre(client, artisan)));
    mission.planifier(DEMAIN, MAINTENANT);
    mission.demarrer(MAINTENANT);
    mission.terminer(MAINTENANT);
    mission.declarerPaiementRecu(true, MAINTENANT);
    repository.sauvegarder(mission);

    Mission relue = repository.trouverParId(mission.getId()).orElseThrow();

    assertThat(relue.getPaiementRecuLe()).isEqualTo(MAINTENANT);
    assertThat(relue.getPaiementEnvoyeLe()).isNull();
  }

  @Test
  void leMotifDAnnulationEstRelu() {
    Mission mission = repository.sauvegarder(mission(offres.creerOffre(client, artisan)));
    mission.annulerAvecMotif("Artisan injoignable", MAINTENANT.plusSeconds(1));
    repository.sauvegarder(mission);

    Mission relue = repository.trouverParId(mission.getId()).orElseThrow();

    assertThat(relue.getStatut()).isEqualTo(StatutMission.ANNULEE);
    assertThat(relue.getMotifAnnulation()).isEqualTo("Artisan injoignable");
  }

  @Test
  void laRueAnonymiseeDUneMissionTermineeEstEnregistree() {
    Mission mission = repository.sauvegarder(mission(offres.creerOffre(client, artisan)));
    mission.annulerAvecMotif("Compte supprime", MAINTENANT.plusSeconds(1));
    repository.sauvegarder(mission);
    mission.anonymiserAdresse(MAINTENANT.plusSeconds(2));
    repository.sauvegarder(mission);

    Mission relue = repository.trouverParId(mission.getId()).orElseThrow();

    assertThat(relue.getAdresse().rue()).isEqualTo(Mission.RUE_SUPPRIMEE);
    assertThat(relue.getAdresse().ville()).isEqualTo(ADRESSE.ville());
  }

  @Test
  void lAdministrateurFiltreLesMissionsParStatutEtOffre() {
    Long offre1 = offres.creerOffre(client, artisan);
    Mission annulee = repository.sauvegarder(mission(offre1));
    annulee.annuler(MAINTENANT.plusSeconds(1));
    repository.sauvegarder(annulee);
    Mission planifiee = repository.sauvegarder(mission(offres.creerOffre(client, artisan)));
    PageRequete page = new PageRequete(0, 20);

    assertThat(repository.rechercher(FiltreMissions.aucun(), page).total()).isEqualTo(2);
    assertThat(
            repository
                .rechercher(new FiltreMissions(StatutMission.PLANIFIEE, null), page)
                .elements())
        .extracting(Mission::getId)
        .containsExactly(planifiee.getId());
    assertThat(repository.rechercher(new FiltreMissions(null, offre1), page).elements())
        .extracting(Mission::getId)
        .containsExactly(annulee.getId());
  }

  @Test
  void laBaseRefuseUnMotifSurUneMissionNonAnnulee() {
    Mission mission = repository.sauvegarder(mission(offres.creerOffre(client, artisan)));

    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    "UPDATE mission SET motif_annulation = 'x' WHERE id = ?", mission.getId()))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void lesMissionsDePlusieursOffresSontLuesDUnCoup() {
    Long premiereOffre = offres.creerOffre(client, artisan);
    Long secondeOffre = offres.creerOffre(client, artisan);
    Long sansMission = offres.creerOffre(client, artisan);
    repository.sauvegarder(mission(premiereOffre));
    repository.sauvegarder(mission(secondeOffre));

    assertThat(repository.trouverParOffres(List.of(premiereOffre, secondeOffre, sansMission)))
        .extracting(Mission::getOffreId)
        .containsExactlyInAnyOrder(premiereOffre, secondeOffre);
  }

  @Test
  void plusieursMissionsSontLuesDUnCoupParLeurIdentifiant() {
    Mission premiere = repository.sauvegarder(mission(offres.creerOffre(client, artisan)));
    Mission seconde = repository.sauvegarder(mission(offres.creerOffre(client, artisan)));

    assertThat(repository.trouverParIds(List.of(premiere.getId(), seconde.getId(), -1L)))
        .extracting(Mission::getId)
        .containsExactlyInAnyOrder(premiere.getId(), seconde.getId());
  }

  @Test
  void uneOffreNAQuUneSeuleMission() {
    Long offreId = offres.creerOffre(client, artisan);
    repository.sauvegarder(mission(offreId));

    assertThatThrownBy(() -> repository.sauvegarder(mission(offreId)))
        .isInstanceOf(RegleMetierException.class)
        .hasMessage("Une mission existe deja pour cette offre");
  }

  @Test
  void uneOffreInexistanteEstRefuseeParLaBase() {
    assertThatThrownBy(() -> repository.sauvegarder(mission(-1L)))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void leClientEtLArtisanRetrouventLeursMissionsPaginees() {
    Long premiere = repository.sauvegarder(mission(offres.creerOffre(client, artisan))).getId();
    Long seconde = repository.sauvegarder(mission(offres.creerOffre(client, artisan))).getId();
    Long autreClient = offres.creerUtilisateur("CLIENT");
    Long autreArtisan = offres.creerArtisan();
    repository.sauvegarder(mission(offres.creerOffre(autreClient, autreArtisan)));

    for (Long utilisateur : new Long[] {client, artisan}) {
      PageResultat<Mission> page =
          repository.trouverParUtilisateur(utilisateur, null, new PageRequete(0, 1));
      assertThat(page.total()).isEqualTo(2);
      assertThat(page.elements()).extracting(Mission::getId).containsExactly(seconde);
      assertThat(
              repository.trouverParUtilisateur(utilisateur, null, new PageRequete(1, 1)).elements())
          .extracting(Mission::getId)
          .containsExactly(premiere);
    }
    assertThat(
            repository
                .trouverParUtilisateur(
                    offres.creerUtilisateur("CLIENT"), null, new PageRequete(0, 20))
                .total())
        .isZero();
  }

  /** Le client annule pendant que l'artisan demarre : le second enregistrement echoue. */
  @Test
  void demarrerUneMissionAnnuleeEntreTempsEchoueEnConflit() {
    Mission planifiee = mission(offres.creerOffre(client, artisan));
    planifiee.planifier(DEMAIN, MAINTENANT);
    Long id = repository.sauvegarder(planifiee).getId();
    TransactionTemplate autreTransaction = new TransactionTemplate(gestionnaireTransactions);
    autreTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

    assertThatThrownBy(
            () ->
                transaction.executer(
                    () -> {
                      Mission lueParLArtisan = repository.trouverParId(id).orElseThrow();
                      autreTransaction.executeWithoutResult(
                          statut -> {
                            Mission lueParLeClient = repository.trouverParId(id).orElseThrow();
                            lueParLeClient.annuler(MAINTENANT);
                            repository.sauvegarder(lueParLeClient);
                          });
                      lueParLArtisan.demarrer(MAINTENANT);
                      return repository.sauvegarder(lueParLArtisan);
                    }))
        .isInstanceOf(ConflitDeConcurrenceException.class);

    assertThat(repository.trouverParId(id).orElseThrow().getStatut())
        .isEqualTo(StatutMission.ANNULEE);
  }

  private static Mission mission(Long offreId) {
    return new Mission(offreId, 45_000L, ADRESSE, MAINTENANT);
  }
}
