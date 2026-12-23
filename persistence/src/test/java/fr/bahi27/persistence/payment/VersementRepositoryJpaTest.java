package fr.bahi27.persistence.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.common.ConflitDeConcurrenceException;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.payment.Commission;
import fr.bahi27.domain.payment.CompteVersement;
import fr.bahi27.domain.payment.EtatCompteVersement;
import fr.bahi27.domain.payment.PaiementMission;
import fr.bahi27.domain.payment.StatutTransfert;
import fr.bahi27.domain.payment.TransfertArtisan;
import fr.bahi27.persistence.MissionsDeTest;
import fr.bahi27.persistence.MissionsDeTest.MissionCreee;
import fr.bahi27.persistence.PersistenceTestConfiguration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(classes = PersistenceTestConfiguration.class)
@Testcontainers
class VersementRepositoryJpaTest {

  private static final Instant MAINTENANT = Instant.now().truncatedTo(ChronoUnit.MICROS);
  private static final PageRequete PREMIERE = new PageRequete(0, 20);

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private CompteVersementRepositoryJpa comptes;
  @Autowired private TransfertArtisanRepositoryJpa transferts;
  @Autowired private PaiementMissionRepositoryJpa paiements;
  @Autowired private JdbcTemplate jdbcTemplate;
  @Autowired private PlatformTransactionManager gestionnaire;

  private MissionsDeTest missions;

  @BeforeEach
  void preparer() {
    missions = new MissionsDeTest(jdbcTemplate);
    missions.vider("transfert_artisan", "compte_versement", "paiement_en_trop", "paiement_mission");
  }

  @Test
  void un_compte_enregistre_se_relit_par_artisan_et_par_identifiant_et_garde_son_etat() {
    MissionCreee mission = missions.creer("TERMINEE");
    CompteVersement compte =
        comptes.sauvegarder(CompteVersement.ouvrir(mission.profilId(), "acct_1", MAINTENANT));
    compte.changerEtat(EtatCompteVersement.ACTIF, MAINTENANT.plusSeconds(5));
    comptes.sauvegarder(compte);

    CompteVersement relu = comptes.trouverParProfilArtisan(mission.profilId()).orElseThrow();

    assertThat(relu.getEtat()).isEqualTo(EtatCompteVersement.ACTIF);
    assertThat(relu.getEtatLe()).isEqualTo(MAINTENANT.plusSeconds(5));
    assertThat(comptes.trouverParCompteExterne("acct_1")).isPresent();
    assertThat(comptes.trouverParCompteExterne("acct_x")).isEmpty();
    assertThat(comptes.trouver(EtatCompteVersement.ACTIF, PREMIERE).total()).isEqualTo(1);
    assertThat(comptes.trouver(EtatCompteVersement.RESTREINT, PREMIERE).total()).isZero();
    assertThat(comptes.trouver(null, PREMIERE).total()).isEqualTo(1);
  }

  @Test
  void un_second_compte_pour_le_meme_artisan_est_un_conflit() {
    Long profil = missions.creer("TERMINEE").profilId();
    comptes.sauvegarder(CompteVersement.ouvrir(profil, "acct_1", MAINTENANT));

    assertThatThrownBy(
            () -> comptes.sauvegarder(CompteVersement.ouvrir(profil, "acct_2", MAINTENANT)))
        .isInstanceOf(ConflitDeConcurrenceException.class);
  }

  @Test
  void un_transfert_enregistre_se_relit_et_un_second_pour_la_mission_est_refuse() {
    PaiementMission paiement = libere(missions.creer("TERMINEE"));
    TransfertArtisan transfert = transferts.sauvegarder(prepare(paiement));
    transfert.reserver(MAINTENANT);
    transfert.reussir("tr_1", MAINTENANT);
    transferts.sauvegarder(transfert);

    TransfertArtisan relu = transferts.trouverParPaiement(paiement.getId()).orElseThrow();

    assertThat(relu.getStatut()).isEqualTo(StatutTransfert.EFFECTUE);
    assertThat(relu.getCommissionCentimes()).isEqualTo(1_500);
    assertThat(relu.getMontantNetCentimes()).isEqualTo(13_500);
    assertThat(relu.getTentatives()).isEqualTo(1);
    assertThat(transferts.trouverParTransfertExterne("tr_1")).isPresent();
    assertThat(transferts.trouverParId(-1L)).isEmpty();
    assertThatThrownBy(() -> transferts.sauvegarder(prepare(paiement)))
        .isInstanceOf(RegleMetierException.class)
        .hasMessage(TransfertArtisanRepositoryJpa.DEJA_PREVU);
  }

  @Test
  void deux_transactions_qui_se_croisent_sur_le_meme_transfert_donnent_un_conflit() {
    Long id = transferts.sauvegarder(prepare(libere(missions.creer("TERMINEE")))).getId();
    TransactionTemplate premiere = new TransactionTemplate(gestionnaire);
    TransactionTemplate seconde = new TransactionTemplate(gestionnaire);
    seconde.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

    assertThatThrownBy(
            () ->
                premiere.executeWithoutResult(
                    etat -> {
                      TransfertArtisan abandonne = transferts.trouverParId(id).orElseThrow();
                      seconde.executeWithoutResult(autre -> reserver(id));
                      abandonne.abandonner(MAINTENANT);
                      transferts.sauvegarder(abandonne);
                    }))
        .isInstanceOf(ConflitDeConcurrenceException.class);
    assertThat(transferts.trouverParId(id).orElseThrow().getStatut())
        .isEqualTo(StatutTransfert.EN_COURS);
  }

  private void reserver(Long id) {
    TransfertArtisan reserve = transferts.trouverParId(id).orElseThrow();
    reserve.reserver(MAINTENANT);
    transferts.sauvegarder(reserve);
  }

  @Test
  void la_reprise_choisit_les_echecs_les_attentes_de_compte_actif_et_les_appels_bloques() {
    TransfertArtisan echec = sauvegarderAvec(StatutTransfert.A_RELANCER, 3);
    sauvegarderAvec(StatutTransfert.A_RELANCER, 20);
    TransfertArtisan bloque = sauvegarderAvec(StatutTransfert.EN_COURS, 1);
    TransfertArtisan attente = sauvegarderAvec(StatutTransfert.EN_ATTENTE_COMPTE, 0);
    sauvegarderAvec(StatutTransfert.EN_ATTENTE_COMPTE, 0);
    sauvegarderAvec(StatutTransfert.EFFECTUE, 1);
    CompteVersement actif =
        CompteVersement.ouvrir(attente.getProfilArtisanId(), "acct_a", MAINTENANT);
    actif.changerEtat(EtatCompteVersement.ACTIF, MAINTENANT);
    comptes.sauvegarder(actif);

    assertThat(transferts.trouverIdsAReprendre(20, MAINTENANT.plusSeconds(60), 50))
        .containsExactly(echec.getId(), bloque.getId(), attente.getId());
    assertThat(transferts.trouverIdsAReprendre(20, MAINTENANT.minusSeconds(60), 1))
        .containsExactly(echec.getId());
    assertThat(transferts.trouver(StatutTransfert.A_RELANCER, PREMIERE).total()).isEqualTo(2);
    assertThat(transferts.trouverParArtisan(echec.getProfilArtisanId(), PREMIERE).elements())
        .extracting(TransfertArtisan::getId)
        .containsExactly(echec.getId());
  }

  private TransfertArtisan sauvegarderAvec(StatutTransfert statut, int tentatives) {
    PaiementMission paiement = libere(missions.creer("TERMINEE"));
    return transferts.sauvegarder(
        new TransfertArtisan(
            new TransfertArtisan.Reference(
                null, paiement.getId(), paiement.getMissionId(), paiement.getProfilArtisanId()),
            new TransfertArtisan.Montants(15_000, 1_500),
            new TransfertArtisan.Suivi(statut, null, tentatives, null),
            new TransfertArtisan.Dates(MAINTENANT, MAINTENANT, null)));
  }

  private PaiementMission libere(MissionCreee mission) {
    PaiementMission paiement =
        PaiementMission.demander(
            mission.missionId(), mission.clientId(), mission.profilId(), 15_000, MAINTENANT);
    paiement.confirmerPaye("pi_" + mission.missionId(), MAINTENANT);
    paiement.liberer(MAINTENANT);
    return paiements.sauvegarder(paiement);
  }

  private static TransfertArtisan prepare(PaiementMission paiement) {
    return TransfertArtisan.preparer(paiement, new Commission(10), MAINTENANT);
  }
}
