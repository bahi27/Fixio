package fr.bahi27.persistence.request;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.LieuDemande;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.request.StatutDemande;
import fr.bahi27.persistence.PersistenceTestConfiguration;
import fr.bahi27.persistence.common.TransactionSpring;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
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
class DemandeRepositoryJpaTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  private static final Instant MAINTENANT = Instant.now().truncatedTo(ChronoUnit.MICROS);

  @Autowired private DemandeRepositoryJpa repository;
  @Autowired private TransactionSpring transaction;
  @Autowired private PlatformTransactionManager gestionnaireTransactions;
  @Autowired private JdbcTemplate jdbcTemplate;

  private DonneesDeTest donnees;
  private Long clientId;
  private Long specialiteId;

  @BeforeEach
  void preparer() {
    donnees = new DonneesDeTest(jdbcTemplate);
    donnees.viderLesTables();
    clientId = donnees.creerUtilisateur("CLIENT");
    specialiteId = donnees.specialites().getFirst();
  }

  @Test
  void sauvegarderPuisRelireDonneLaMemeDemande() {
    Demande enregistree = repository.sauvegarder(demande(clientId, specialiteId, MAINTENANT));

    Demande relue = repository.trouverParId(enregistree.getId()).orElseThrow();

    assertThat(relue.getClientId()).isEqualTo(clientId);
    assertThat(relue.getSpecialiteId()).isEqualTo(specialiteId);
    assertThat(relue.getAdresseId()).isEqualTo(99L);
    assertThat(relue.getCodePostal()).isEqualTo("75011");
    assertThat(relue.getVille()).isEqualTo("Paris");
    assertThat(relue.getTitre()).isEqualTo("Fuite sous l'evier");
    assertThat(relue.getDescription()).isEqualTo("L'eau coule sous l'evier");
    assertThat(relue.getBudgetMinCentimes()).isEqualTo(10_000L);
    assertThat(relue.getBudgetMaxCentimes()).isEqualTo(20_000L);
    assertThat(relue.getUrgence()).isEqualTo(NiveauUrgence.URGENTE);
    assertThat(relue.getDateInterventionSouhaitee()).isEqualTo(MAINTENANT.plus(3, ChronoUnit.DAYS));
    assertThat(relue.getStatut()).isEqualTo(StatutDemande.BROUILLON);
    assertThat(relue.getCreeLe()).isEqualTo(MAINTENANT);
    assertThat(relue.getModifieLe()).isEqualTo(MAINTENANT);
  }

  @Test
  void uneDemandeSansBudgetEstRelueSansBudget() {
    Demande demande =
        new Demande(
            clientId,
            specialiteId,
            new LieuDemande(99L, "75011", "Paris"),
            "Petit travail",
            "Details",
            null,
            null,
            NiveauUrgence.NORMALE,
            MAINTENANT.plus(3, ChronoUnit.DAYS),
            MAINTENANT);

    Demande relue = repository.trouverParId(repository.sauvegarder(demande).getId()).orElseThrow();

    assertThat(relue.getBudgetMinCentimes()).isNull();
  }

  @Test
  void laPrecisionDuMetierEstRelue() {
    Demande demande = demande(clientId, specialiteId, MAINTENANT);
    demande.preciserMetier("Poser une etagere");

    Demande relue = repository.trouverParId(repository.sauvegarder(demande).getId()).orElseThrow();

    assertThat(relue.getPrecisionMetier()).isEqualTo("Poser une etagere");
  }

  @Test
  void uneMiseAJourGardeLIdentifiantEtEnregistreLeStatut() {
    Demande enregistree = repository.sauvegarder(demande(clientId, specialiteId, MAINTENANT));

    enregistree.publier(MAINTENANT.plusSeconds(1));
    repository.sauvegarder(enregistree);

    Demande relue = repository.trouverParId(enregistree.getId()).orElseThrow();
    assertThat(relue.getStatut()).isEqualTo(StatutDemande.PUBLIEE);
    assertThat(relue.getModifieLe()).isEqualTo(MAINTENANT.plusSeconds(1));
  }

  @Test
  void plusieursDemandesSontLuesDUnCoupParLeurIdentifiant() {
    Long premiere = repository.sauvegarder(demande(clientId, specialiteId, MAINTENANT)).getId();
    Long seconde = repository.sauvegarder(demande(clientId, specialiteId, MAINTENANT)).getId();
    repository.sauvegarder(demande(clientId, specialiteId, MAINTENANT));

    assertThat(repository.trouverParIds(List.of(premiere, seconde)))
        .extracting(Demande::getId)
        .containsExactlyInAnyOrder(premiere, seconde);
  }

  @Test
  void lesDemandesDUnClientSontPagineesDesPlusRecentesAuxPlusAnciennes() {
    Long autreClient = donnees.creerUtilisateur("CLIENT");
    repository.sauvegarder(demande(clientId, specialiteId, MAINTENANT));
    repository.sauvegarder(demande(clientId, specialiteId, MAINTENANT.plusSeconds(2)));
    repository.sauvegarder(demande(clientId, specialiteId, MAINTENANT.plusSeconds(1)));
    repository.sauvegarder(demande(autreClient, specialiteId, MAINTENANT));

    PageResultat<Demande> premiere = repository.trouverParClient(clientId, new PageRequete(0, 2));
    PageResultat<Demande> seconde = repository.trouverParClient(clientId, new PageRequete(1, 2));

    assertThat(premiere.total()).isEqualTo(3);
    assertThat(premiere.elements())
        .extracting(Demande::getCreeLe)
        .containsExactly(MAINTENANT.plusSeconds(2), MAINTENANT.plusSeconds(1));
    assertThat(seconde.elements()).extracting(Demande::getCreeLe).containsExactly(MAINTENANT);
  }

  @Test
  void seulsLesBrouillonsEtLesPublieesDuClientComptentCommeOuvertes() {
    repository.sauvegarder(demande(clientId, specialiteId, MAINTENANT));
    publier(demande(clientId, specialiteId, MAINTENANT));
    Demande annulee = repository.sauvegarder(demande(clientId, specialiteId, MAINTENANT));
    annulee.annuler(MAINTENANT);
    repository.sauvegarder(annulee);
    repository.sauvegarder(demande(donnees.creerUtilisateur("CLIENT"), specialiteId, MAINTENANT));

    assertThat(repository.compterOuvertes(clientId)).isEqualTo(2);
  }

  @Test
  void seulesLesDemandesPublieesDesSpecialitesDemandeesSontTrouvees() {
    List<Long> specialites = donnees.specialites();
    Long autreSpecialite = specialites.get(1);
    Long publieeId = publier(demande(clientId, specialiteId, MAINTENANT)).getId();
    publier(demande(clientId, autreSpecialite, MAINTENANT));
    repository.sauvegarder(demande(clientId, specialiteId, MAINTENANT));

    PageResultat<Demande> trouvees =
        repository.trouverPubliees(List.of(specialiteId), Set.of(), new PageRequete(0, 20));

    assertThat(trouvees.total()).isEqualTo(1);
    assertThat(trouvees.elements()).extracting(Demande::getId).containsExactly(publieeId);
    assertThat(
            repository
                .trouverPubliees(
                    List.of(specialiteId, autreSpecialite), Set.of(), new PageRequete(0, 20))
                .total())
        .isEqualTo(2);
  }

  @Test
  void lesDemandesDesCodesPostauxExclusNeSontPasTrouvees() {
    Demande publiee = publier(demande(clientId, specialiteId, MAINTENANT));
    PageRequete page = new PageRequete(0, 20);
    Set<String> sonCode = Set.of(publiee.getCodePostal());

    assertThat(repository.trouverPubliees(List.of(specialiteId), sonCode, page).total()).isZero();
    assertThat(repository.trouverPubliees(List.of(specialiteId), Set.of("00000"), page).total())
        .isEqualTo(1);
  }

  @Test
  void sansSpecialiteAucuneDemandeNEstTrouvee() {
    publier(demande(clientId, specialiteId, MAINTENANT));

    PageResultat<Demande> trouvees =
        repository.trouverPubliees(List.of(), Set.of(), new PageRequete(0, 20));

    assertThat(trouvees.total()).isZero();
    assertThat(trouvees.elements()).isEmpty();
  }

  @Test
  void unClientInexistantEstRefuseParLaBase() {
    assertThatThrownBy(() -> repository.sauvegarder(demande(-1L, specialiteId, MAINTENANT)))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void unBudgetIncoherentEstRefuseParLaBase() {
    Long id = repository.sauvegarder(demande(clientId, specialiteId, MAINTENANT)).getId();

    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    "UPDATE demande SET budget_min_centimes = 30000 WHERE id = ?", id))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  /**
   * Deux transactions lisent la meme demande et la modifient : la seconde a enregistrer echoue.
   * Sans {@code @Version} sur l'entite, les deux mises a jour passeraient et ce test echouerait.
   */
  @Test
  void laSecondeModificationConcurrenteEchoueEnConflit() {
    Long id = publier(demande(clientId, specialiteId, MAINTENANT)).getId();
    TransactionTemplate autreTransaction = new TransactionTemplate(gestionnaireTransactions);
    autreTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

    assertThatThrownBy(
            () ->
                transaction.executer(
                    () -> {
                      Demande lueEnPremier = repository.trouverParId(id).orElseThrow();
                      autreTransaction.executeWithoutResult(
                          statut -> {
                            Demande lueEnSecond = repository.trouverParId(id).orElseThrow();
                            lueEnSecond.annuler(MAINTENANT);
                            repository.sauvegarder(lueEnSecond);
                          });
                      lueEnPremier.attribuer(MAINTENANT);
                      return repository.sauvegarder(lueEnPremier);
                    }))
        .isInstanceOf(ConflitDeConcurrenceException.class);

    assertThat(repository.trouverParId(id).orElseThrow().getStatut())
        .isEqualTo(StatutDemande.ANNULEE);
  }

  private Demande publier(Demande demande) {
    Demande enregistree = repository.sauvegarder(demande);
    enregistree.publier(MAINTENANT);
    return repository.sauvegarder(enregistree);
  }

  private static Demande demande(Long clientId, Long specialiteId, Instant creeLe) {
    return new Demande(
        clientId,
        specialiteId,
        new LieuDemande(99L, "75011", "Paris"),
        "Fuite sous l'evier",
        "L'eau coule sous l'evier",
        10_000L,
        20_000L,
        NiveauUrgence.URGENTE,
        MAINTENANT.plus(3, ChronoUnit.DAYS),
        creeLe);
  }
}
