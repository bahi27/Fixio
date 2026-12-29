package fr.bahi27.persistence.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bahi27.domain.catalog.ArtisanSpecialite;
import fr.bahi27.domain.catalog.CategorieMetier;
import fr.bahi27.domain.catalog.MoyenPaiement;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.catalog.StatutVerification;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.persistence.PersistenceTestConfiguration;
import fr.bahi27.persistence.user.UtilisateurRepositoryJpa;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(classes = PersistenceTestConfiguration.class)
@Testcontainers
class ProfilArtisanRepositoryJpaTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private ProfilArtisanRepositoryJpa repository;

  @Autowired private CategorieMetierRepositoryJpa categorieRepository;

  @Autowired private SpecialiteRepositoryJpa specialiteRepository;

  @Autowired private UtilisateurRepositoryJpa utilisateurRepository;

  @Autowired private JdbcTemplate jdbcTemplate;

  private Long plomberieId;

  @BeforeEach
  void viderLesTables() {
    jdbcTemplate.update("DELETE FROM artisan_specialite");
    jdbcTemplate.update("DELETE FROM profil_artisan");
    jdbcTemplate.update("DELETE FROM specialite");
    jdbcTemplate.update("DELETE FROM categorie_metier");
    plomberieId = categorieRepository.sauvegarder(uneCategorie("Plomberie")).getId();
  }

  @Test
  void sauvegarderPuisRelireDonneLeMemeProfilAvecSesSpecialites() {
    Instant dateCreation = Instant.parse("2026-11-24T09:00:00.123456Z");
    Long utilisateurId = creerUtilisateur();
    Long specialiteId = creerSpecialite(plomberieId, "Fuite d'eau");
    ArtisanSpecialite lien =
        new ArtisanSpecialite(null, specialiteId, 4500L, 7, dateCreation, dateCreation);
    ProfilArtisan profil =
        new ProfilArtisan(
            null,
            utilisateurId,
            "Plomberie Durand",
            "73282932000074",
            "Saint-Étienne",
            "Plombier",
            true,
            StatutVerification.EN_ATTENTE,
            0.0,
            0,
            dateCreation,
            dateCreation,
            List.of(lien));

    ProfilArtisan enregistre = repository.sauvegarder(profil);
    ProfilArtisan relu = repository.trouverParId(enregistre.getId()).orElseThrow();

    assertThat(relu.getUtilisateurId()).isEqualTo(utilisateurId);
    assertThat(relu.getNomAffichage()).isEqualTo("Plomberie Durand");
    assertThat(relu.getNumeroSiret()).isEqualTo("73282932000074");
    assertThat(relu.getVilleIntervention()).isEqualTo("Saint-Étienne");
    assertThat(relu.getVilleNormalisee()).isEqualTo("saint-etienne");
    assertThat(relu.getDescription()).isEqualTo("Plombier");
    assertThat(relu.estDisponible()).isTrue();
    assertThat(relu.getStatutVerification()).isEqualTo(StatutVerification.EN_ATTENTE);
    assertThat(relu.getNoteMoyenne()).isZero();
    assertThat(relu.getNombreAvis()).isZero();
    assertThat(relu.getCreeLe()).isEqualTo(dateCreation);
    assertThat(relu.getModifieLe()).isEqualTo(dateCreation);
    assertThat(relu.getSpecialites()).hasSize(1);
    ArtisanSpecialite lienRelu = relu.getSpecialites().getFirst();
    assertThat(lienRelu.getId()).isNotNull();
    assertThat(lienRelu.getSpecialiteId()).isEqualTo(specialiteId);
    assertThat(lienRelu.getTarifHoraireIndicatifCentimes()).isEqualTo(4500L);
    assertThat(lienRelu.getAnneesExperience()).isEqualTo(7);
    assertThat(lienRelu.getCreeLe()).isEqualTo(dateCreation);
    assertThat(lienRelu.getModifieLe()).isEqualTo(dateCreation);
  }

  @Test
  void leSuiviDeLaVerificationEstConserve() {
    ProfilArtisan profil = unProfil(creerUtilisateur(), "73282932000074");
    profil.noterResultatAnnuaire(ResultatAnnuaire.INTROUVABLE);

    ProfilArtisan relu =
        repository.trouverParId(repository.sauvegarder(profil).getId()).orElseThrow();

    assertThat(relu.getSuivi().annuaire()).isEqualTo(ResultatAnnuaire.INTROUVABLE);
    assertThat(relu.getSuivi().motifRefus()).isNull();
    assertThat(relu.getSuivi().decideLe()).isNull();
  }

  @Test
  void lesMoyensDePaiementAcceptesSontRelus() {
    ProfilArtisan profil = unProfil(creerUtilisateur(), "35600000000048");
    profil.choisirMoyensPaiement(List.of(MoyenPaiement.CHEQUE, MoyenPaiement.VIREMENT));

    ProfilArtisan relu =
        repository.trouverParId(repository.sauvegarder(profil).getId()).orElseThrow();

    assertThat(relu.getMoyensPaiement())
        .containsExactlyInAnyOrder(MoyenPaiement.CHEQUE, MoyenPaiement.VIREMENT);
  }

  @Test
  void unSiretDejaUtiliseEstRefuse() {
    Long premierUtilisateur = creerUtilisateur();
    Long secondUtilisateur = creerUtilisateur();
    repository.sauvegarder(unProfil(premierUtilisateur, "35600000000048"));

    assertThatThrownBy(() -> repository.sauvegarder(unProfil(secondUtilisateur, "35600000000048")))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void unUtilisateurNePeutAvoirQuUnProfil() {
    Long utilisateurId = creerUtilisateur();
    repository.sauvegarder(unProfil(utilisateurId, "35600000000048"));

    assertThatThrownBy(() -> repository.sauvegarder(unProfil(utilisateurId, "55210055400013")))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void unProfilSansUtilisateurExistantEstRefuse() {
    assertThatThrownBy(() -> repository.sauvegarder(unProfil(999L, "35600000000048")))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void uneSpecialiteInconnueEstRefusee() {
    Long utilisateurId = creerUtilisateur();
    ProfilArtisan profil = unProfil(utilisateurId, "35600000000048");
    profil.ajouterSpecialite(999L, 4500L, 5);

    assertThatThrownBy(() -> repository.sauvegarder(profil))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void laPrecisionDuMetierEstRelue() {
    Long specialiteId = creerSpecialite(plomberieId, "Fuite d'eau");
    ProfilArtisan profil = unProfil(creerUtilisateur(), "35600000000048");
    profil.ajouterSpecialite(specialiteId, 4500L, 5);
    profil.preciserMetier(specialiteId, "Vitrier");

    ProfilArtisan relu =
        repository.trouverParId(repository.sauvegarder(profil).getId()).orElseThrow();

    assertThat(relu.getSpecialites().getFirst().getPrecisionMetier()).isEqualTo("Vitrier");
  }

  @Test
  void retirerUneSpecialiteLaSupprimeEnBase() {
    Long utilisateurId = creerUtilisateur();
    Long specialiteId = creerSpecialite(plomberieId, "Fuite d'eau");
    ProfilArtisan profil = unProfil(utilisateurId, "35600000000048");
    profil.ajouterSpecialite(specialiteId, 4500L, 5);
    ProfilArtisan enregistre = repository.sauvegarder(profil);

    enregistre.retirerSpecialite(specialiteId);
    repository.sauvegarder(enregistre);

    assertThat(repository.trouverParId(enregistre.getId()).orElseThrow().getSpecialites())
        .isEmpty();
  }

  @Test
  void modifierUneSpecialiteMetAJourLaLigneExistante() {
    Long utilisateurId = creerUtilisateur();
    Long specialiteId = creerSpecialite(plomberieId, "Fuite d'eau");
    ProfilArtisan profil = unProfil(utilisateurId, "35600000000048");
    profil.ajouterSpecialite(specialiteId, 4500L, 5);
    ProfilArtisan enregistre = repository.sauvegarder(profil);

    enregistre.modifierSpecialite(specialiteId, 6200L, 9);
    repository.sauvegarder(enregistre);

    List<ArtisanSpecialite> liens =
        repository.trouverParId(enregistre.getId()).orElseThrow().getSpecialites();
    assertThat(liens).hasSize(1);
    assertThat(liens.getFirst().getTarifHoraireIndicatifCentimes()).isEqualTo(6200L);
    assertThat(liens.getFirst().getAnneesExperience()).isEqualTo(9);
  }

  @Test
  void trouverParUtilisateurEtParSiretRetrouventLeProfil() {
    Long utilisateurId = creerUtilisateur();
    ProfilArtisan enregistre = repository.sauvegarder(unProfil(utilisateurId, "81923456700033"));

    assertThat(repository.trouverParUtilisateur(utilisateurId))
        .map(ProfilArtisan::getId)
        .contains(enregistre.getId());
    assertThat(repository.trouverParSiret("81923456700033"))
        .map(ProfilArtisan::getId)
        .contains(enregistre.getId());
    assertThat(repository.trouverParSiret("12345678900049")).isEmpty();
    assertThat(repository.trouverParUtilisateur(999L)).isEmpty();
  }

  @Test
  void trouverParIdsRendLesProfilsDemandesAvecLeursSpecialites() {
    Long specialiteId = creerSpecialite(plomberieId, "Fuite d'eau");
    ProfilArtisan premier = unProfil(creerUtilisateur(), "10000000000008");
    premier.ajouterSpecialite(specialiteId, 4500L, 3);
    Long premierId = repository.sauvegarder(premier).getId();
    Long secondId = repository.sauvegarder(unProfil(creerUtilisateur(), "10000000000016")).getId();

    List<ProfilArtisan> trouves = repository.trouverParIds(List.of(premierId, 999_999L));

    assertThat(trouves).extracting(ProfilArtisan::getId).containsExactly(premierId);
    assertThat(trouves.getFirst().getSpecialites()).hasSize(1);
    assertThat(repository.trouverParIds(List.of(premierId, secondId))).hasSize(2);
    assertThat(repository.trouverParIds(List.of())).isEmpty();
  }

  @Test
  void trouverParStatutPagineLesProfilsDesPlusAnciensAuxPlusRecents() {
    Long premierId = repository.sauvegarder(unProfil(creerUtilisateur(), "10000000000008")).getId();
    Long secondId = repository.sauvegarder(unProfil(creerUtilisateur(), "10000000000016")).getId();
    ProfilArtisan verifie = unProfil(creerUtilisateur(), "10000000000024");
    verifie.verifier();
    repository.sauvegarder(verifie);

    PageResultat<ProfilArtisan> page =
        repository.trouverParStatut(StatutVerification.EN_ATTENTE, new PageRequete(0, 1));

    assertThat(page.total()).isEqualTo(2);
    assertThat(page.elements()).extracting(ProfilArtisan::getId).containsExactly(premierId);
    assertThat(
            repository
                .trouverParStatut(StatutVerification.EN_ATTENTE, new PageRequete(1, 1))
                .elements())
        .extracting(ProfilArtisan::getId)
        .containsExactly(secondId);
  }

  @Test
  void trouverDisponiblesNeRendQueLesArtisansVerifiesDeLaVille() {
    ProfilArtisan verifie = unProfil(creerUtilisateur(), "73282932000074");
    verifie.verifier();
    Long attendu = repository.sauvegarder(verifie).getId();
    repository.sauvegarder(unProfil(creerUtilisateur(), "55210055400013"));

    assertThat(repository.trouverDisponibles("lyon"))
        .extracting(ProfilArtisan::getId)
        .containsExactly(attendu);
    assertThat(repository.trouverDisponibles("marseille")).isEmpty();
  }

  private Long creerUtilisateur() {
    Instant dateCreation = Instant.parse("2026-11-24T09:00:00.000001Z");
    Utilisateur utilisateur =
        new Utilisateur(
            null,
            "artisan" + System.nanoTime() + "@example.com",
            "hash",
            "Martin",
            "Paul",
            null,
            Role.ARTISAN,
            StatutUtilisateur.ACTIF,
            dateCreation,
            dateCreation);
    return utilisateurRepository.sauvegarder(utilisateur).getId();
  }

  private Long creerSpecialite(Long categorieId, String nom) {
    Instant dateCreation = Instant.parse("2026-11-24T09:30:00.654321Z");
    return specialiteRepository
        .sauvegarder(new Specialite(null, categorieId, nom, null, dateCreation, dateCreation))
        .getId();
  }

  private CategorieMetier uneCategorie(String nom) {
    Instant dateCreation = Instant.parse("2026-11-24T09:00:00.000001Z");
    return new CategorieMetier(null, nom, null, dateCreation, dateCreation);
  }

  private ProfilArtisan unProfil(Long utilisateurId, String siret) {
    return new ProfilArtisan(utilisateurId, "Plomberie Durand", siret, "Lyon", "Artisan");
  }
}
