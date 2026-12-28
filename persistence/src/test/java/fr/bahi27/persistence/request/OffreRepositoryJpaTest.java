package fr.bahi27.persistence.request;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.LieuDemande;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.StatutOffre;
import fr.bahi27.persistence.PersistenceTestConfiguration;
import fr.bahi27.persistence.common.TransactionSpring;
import java.sql.Timestamp;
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
class OffreRepositoryJpaTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  private static final Instant MAINTENANT = Instant.now().truncatedTo(ChronoUnit.MICROS);
  private static final Instant DANS_UNE_SEMAINE = MAINTENANT.plus(7, ChronoUnit.DAYS);

  @Autowired private OffreRepositoryJpa repository;
  @Autowired private DemandeRepositoryJpa demandeRepository;
  @Autowired private TransactionSpring transaction;
  @Autowired private PlatformTransactionManager gestionnaireTransactions;
  @Autowired private JdbcTemplate jdbcTemplate;

  private DonneesDeTest donnees;
  private Long demandeId;
  private Long artisanId;

  @BeforeEach
  void preparer() {
    donnees = new DonneesDeTest(jdbcTemplate);
    donnees.viderLesTables();
    demandeId = creerDemande();
    artisanId = donnees.creerProfilArtisan();
  }

  @Test
  void sauvegarderPuisRelireDonneLaMemeOffre() {
    Offre enregistree = repository.sauvegarder(offre(demandeId, artisanId));

    Offre relue = repository.trouverParId(enregistree.getId()).orElseThrow();

    assertThat(relue.getDemandeId()).isEqualTo(demandeId);
    assertThat(relue.getArtisanId()).isEqualTo(artisanId);
    assertThat(relue.getPrixProposeCentimes()).isEqualTo(45_000L);
    assertThat(relue.getDescription()).isEqualTo("Remplacement du siphon");
    assertThat(relue.getDureeEstimeeHeures()).isEqualTo(2.5);
    assertThat(relue.getDateExpiration()).isEqualTo(DANS_UNE_SEMAINE);
    assertThat(relue.getStatut()).isEqualTo(StatutOffre.EN_ATTENTE);
    assertThat(relue.getCreeLe()).isEqualTo(MAINTENANT);
  }

  @Test
  void lesOffresDUneDemandeSontToutesRenduesDansLOrdreDeCreation() {
    Long autreArtisan = donnees.creerProfilArtisan();
    Long premiere = repository.sauvegarder(offre(demandeId, artisanId)).getId();
    Long seconde = repository.sauvegarder(offre(demandeId, autreArtisan)).getId();
    repository.sauvegarder(offre(creerDemande(), artisanId));

    assertThat(repository.trouverParDemande(demandeId))
        .extracting(Offre::getId)
        .containsExactly(premiere, seconde);
  }

  @Test
  void lesOffresDePlusieursDemandesEtPlusieursIdsSontLuesDUnCoup() {
    Long autreDemande = creerDemande();
    Long premiere = repository.sauvegarder(offre(demandeId, artisanId)).getId();
    Long seconde = repository.sauvegarder(offre(autreDemande, artisanId)).getId();
    repository.sauvegarder(offre(creerDemande(), artisanId));

    assertThat(repository.trouverParDemandes(List.of(demandeId, autreDemande)))
        .extracting(Offre::getId)
        .containsExactly(premiere, seconde);
    assertThat(repository.trouverParIds(List.of(seconde)))
        .extracting(Offre::getId)
        .containsExactly(seconde);
    assertThat(repository.trouverParDemandes(List.of())).isEmpty();
  }

  @Test
  void unArtisanNePeutPasFaireDeuxOffresSurLaMemeDemande() {
    repository.sauvegarder(offre(demandeId, artisanId));

    assertThatThrownBy(() -> repository.sauvegarder(offre(demandeId, artisanId)))
        .isInstanceOf(RegleMetierException.class)
        .hasMessage("Vous avez deja fait une offre sur cette demande");
  }

  @Test
  void uneOffreRetireeBloqueToujoursUneNouvelleOffre() {
    Offre retiree = repository.sauvegarder(offre(demandeId, artisanId));
    retiree.retirer(MAINTENANT);
    repository.sauvegarder(retiree);

    assertThatThrownBy(() -> repository.sauvegarder(offre(demandeId, artisanId)))
        .isInstanceOf(RegleMetierException.class)
        .hasMessage("Vous avez deja fait une offre sur cette demande");
  }

  @Test
  void seulesLesOffresEnAttenteDeLArtisanSontComptees() {
    repository.sauvegarder(offre(demandeId, artisanId));
    Offre retiree = repository.sauvegarder(offre(creerDemande(), artisanId));
    retiree.retirer(MAINTENANT);
    repository.sauvegarder(retiree);
    repository.sauvegarder(offre(demandeId, donnees.creerProfilArtisan()));

    assertThat(repository.compterEnAttente(artisanId)).isEqualTo(1);
  }

  @Test
  void lOffreDUnArtisanSurUneDemandeEstRetrouvee() {
    Long id = repository.sauvegarder(offre(demandeId, artisanId)).getId();

    assertThat(repository.trouverParDemandeEtArtisan(demandeId, artisanId))
        .map(Offre::getId)
        .contains(id);
    assertThat(repository.trouverParDemandeEtArtisan(demandeId, artisanId + 1)).isEmpty();
  }

  @Test
  void lesOffresDUnArtisanSontPagineesDesPlusRecentesAuxPlusAnciennes() {
    Long premiere = repository.sauvegarder(offre(demandeId, artisanId)).getId();
    Long seconde = repository.sauvegarder(offre(creerDemande(), artisanId)).getId();
    repository.sauvegarder(offre(demandeId, donnees.creerProfilArtisan()));

    PageResultat<Offre> page = repository.trouverParArtisan(artisanId, new PageRequete(0, 1));

    assertThat(page.total()).isEqualTo(2);
    assertThat(page.elements()).extracting(Offre::getId).containsExactly(seconde);
    assertThat(repository.trouverParArtisan(artisanId, new PageRequete(1, 1)).elements())
        .extracting(Offre::getId)
        .containsExactly(premiere);
  }

  @Test
  void lesOffresRecuesSurUneDemandeSontPaginees() {
    repository.sauvegarder(offre(demandeId, artisanId));
    Long seconde = repository.sauvegarder(offre(demandeId, donnees.creerProfilArtisan())).getId();
    repository.sauvegarder(offre(creerDemande(), artisanId));

    PageResultat<Offre> page = repository.trouverParDemande(demandeId, new PageRequete(0, 1));

    assertThat(page.total()).isEqualTo(2);
    assertThat(page.elements()).extracting(Offre::getId).containsExactly(seconde);
  }

  @Test
  void seulesLesOffresEnAttenteExpireesSontTrouveesDansLaLimite() {
    Long expiree = repository.sauvegarder(offre(demandeId, artisanId)).getId();
    Long expireePlusRecente =
        repository.sauvegarder(offre(demandeId, donnees.creerProfilArtisan())).getId();
    Offre retiree = repository.sauvegarder(offre(demandeId, donnees.creerProfilArtisan()));
    retiree.retirer(MAINTENANT);
    repository.sauvegarder(retiree);
    repository.sauvegarder(offre(creerDemande(), artisanId));
    expirerEnBase(expiree, MAINTENANT.minusSeconds(120));
    expirerEnBase(expireePlusRecente, MAINTENANT.minusSeconds(60));
    expirerEnBase(retiree.getId(), MAINTENANT.minusSeconds(60));

    assertThat(repository.trouverEnAttenteExpirees(MAINTENANT, 10))
        .extracting(Offre::getId)
        .containsExactly(expiree, expireePlusRecente);
    assertThat(repository.trouverEnAttenteExpirees(MAINTENANT, 1))
        .extracting(Offre::getId)
        .containsExactly(expiree);
  }

  private void expirerEnBase(Long offreId, Instant dateExpiration) {
    jdbcTemplate.update(
        "UPDATE offre SET date_expiration = ? WHERE id = ?",
        Timestamp.from(dateExpiration),
        offreId);
  }

  @Test
  void unPrixHorsBornesEstRefuseParLaBase() {
    Long id = repository.sauvegarder(offre(demandeId, artisanId)).getId();

    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    "UPDATE offre SET prix_propose_centimes = 10000001 WHERE id = ?", id))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void unArtisanInexistantEstRefuseParLaBase() {
    assertThatThrownBy(() -> repository.sauvegarder(offre(demandeId, -1L)))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  /** L'expiration passe pendant qu'une acceptation est en cours : l'acceptation echoue. */
  @Test
  void accepterUneOffreExpireeEntreTempsEchoueEnConflit() {
    Long id = repository.sauvegarder(offre(demandeId, artisanId)).getId();
    TransactionTemplate autreTransaction = new TransactionTemplate(gestionnaireTransactions);
    autreTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

    assertThatThrownBy(
            () ->
                transaction.executer(
                    () -> {
                      Offre lueParLeClient = repository.trouverParId(id).orElseThrow();
                      autreTransaction.executeWithoutResult(
                          statut -> {
                            Offre lueParLaTache = repository.trouverParId(id).orElseThrow();
                            lueParLaTache.expirer(DANS_UNE_SEMAINE);
                            repository.sauvegarder(lueParLaTache);
                          });
                      lueParLeClient.accepter(MAINTENANT);
                      return repository.sauvegarder(lueParLeClient);
                    }))
        .isInstanceOf(ConflitDeConcurrenceException.class);

    assertThat(repository.trouverParId(id).orElseThrow().getStatut())
        .isEqualTo(StatutOffre.EXPIREE);
  }

  private Long creerDemande() {
    Long clientId = donnees.creerUtilisateur("CLIENT");
    Demande demande =
        new Demande(
            clientId,
            donnees.specialites().getFirst(),
            new LieuDemande(1L, "75011", "Paris"),
            "Titre",
            "Description",
            1_000L,
            2_000L,
            NiveauUrgence.NORMALE,
            DANS_UNE_SEMAINE,
            MAINTENANT);
    return demandeRepository.sauvegarder(demande).getId();
  }

  private static Offre offre(Long demandeId, Long artisanId) {
    return new Offre(
        demandeId, artisanId, 45_000L, "Remplacement du siphon", 2.5, DANS_UNE_SEMAINE, MAINTENANT);
  }
}
