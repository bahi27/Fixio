package fr.bahi27.persistence.request;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.FiltreDemandes;
import fr.bahi27.domain.request.FiltreOffres;
import fr.bahi27.domain.request.LieuDemande;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.StatutDemande;
import fr.bahi27.domain.request.StatutOffre;
import fr.bahi27.persistence.PersistenceTestConfiguration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Listes de l'ADMIN : filtres facultatifs, tri par date, et masquage d'une demande. */
@SpringBootTest(classes = PersistenceTestConfiguration.class)
@Testcontainers
class RechercheAdministrationJpaTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  private static final Instant MAINTENANT = Instant.now().truncatedTo(ChronoUnit.MICROS);
  private static final PageRequete PAGE = new PageRequete(0, 20);

  @Autowired private DemandeRepositoryJpa demandes;
  @Autowired private OffreRepositoryJpa offres;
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
  void une_demande_masquee_est_relue_masquee_et_sort_de_la_liste_des_artisans() {
    Demande visible = publiee(clientId, specialiteId, MAINTENANT);
    Demande masquee = publiee(clientId, specialiteId, MAINTENANT.plusSeconds(1));
    masquee.masquer(MAINTENANT.plusSeconds(2));
    demandes.sauvegarder(masquee);

    assertThat(demandes.trouverParId(masquee.getId()).orElseThrow().getMasqueeLe())
        .isEqualTo(MAINTENANT.plusSeconds(2));
    assertThat(demandes.trouverPubliees(List.of(specialiteId), Set.of(), PAGE).elements())
        .extracting(Demande::getId)
        .containsExactly(visible.getId());
    assertThat(ids(new FiltreDemandes(null, null, null, true))).containsExactly(masquee.getId());
    assertThat(ids(new FiltreDemandes(null, null, null, false))).containsExactly(visible.getId());
  }

  @Test
  void les_demandes_se_filtrent_par_statut_specialite_et_client() {
    Long autreClient = donnees.creerUtilisateur("CLIENT");
    Long autreSpecialite = donnees.specialites().get(1);
    Demande brouillon = demandes.sauvegarder(demande(clientId, specialiteId, MAINTENANT));
    Demande publiee = publiee(autreClient, autreSpecialite, MAINTENANT.plusSeconds(1));

    assertThat(ids(FiltreDemandes.aucun())).containsExactly(publiee.getId(), brouillon.getId());
    assertThat(ids(new FiltreDemandes(StatutDemande.BROUILLON, null, null, null)))
        .containsExactly(brouillon.getId());
    assertThat(ids(new FiltreDemandes(null, autreSpecialite, null, null)))
        .containsExactly(publiee.getId());
    assertThat(ids(new FiltreDemandes(null, null, clientId, null)))
        .containsExactly(brouillon.getId());
    assertThat(demandes.rechercher(FiltreDemandes.aucun(), new PageRequete(1, 1)).total())
        .isEqualTo(2);
  }

  @Test
  void les_offres_se_filtrent_par_statut_demande_et_artisan() {
    Long demandeId = publiee(clientId, specialiteId, MAINTENANT).getId();
    Long artisan1 = donnees.creerProfilArtisan();
    Long artisan2 = donnees.creerProfilArtisan();
    Offre premiere = offres.sauvegarder(offre(demandeId, artisan1));
    Offre seconde = offres.sauvegarder(offre(demandeId, artisan2));
    seconde.retirer(MAINTENANT.plusSeconds(1));
    offres.sauvegarder(seconde);

    assertThat(offres.rechercher(FiltreOffres.aucun(), PAGE).total()).isEqualTo(2);
    assertThat(
            offres
                .rechercher(new FiltreOffres(StatutOffre.EN_ATTENTE, null, null), PAGE)
                .elements())
        .extracting(Offre::getId)
        .containsExactly(premiere.getId());
    assertThat(offres.rechercher(new FiltreOffres(null, demandeId, artisan2), PAGE).elements())
        .extracting(Offre::getId)
        .containsExactly(seconde.getId());
    assertThat(offres.rechercher(new FiltreOffres(null, -1L, null), PAGE).total()).isZero();
  }

  private List<Long> ids(FiltreDemandes filtre) {
    return demandes.rechercher(filtre, PAGE).elements().stream().map(Demande::getId).toList();
  }

  private Demande publiee(Long client, Long specialite, Instant creeLe) {
    Demande enregistree = demandes.sauvegarder(demande(client, specialite, creeLe));
    enregistree.publier(MAINTENANT);
    return demandes.sauvegarder(enregistree);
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

  private static Offre offre(Long demandeId, Long artisanId) {
    return new Offre(
        demandeId,
        artisanId,
        15_000L,
        "Remplacement du joint",
        2.0,
        MAINTENANT.plus(5, ChronoUnit.DAYS),
        MAINTENANT);
  }
}
