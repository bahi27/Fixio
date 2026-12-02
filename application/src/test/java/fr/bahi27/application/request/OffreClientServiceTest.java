package fr.bahi27.application.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.application.catalog.CatalogueService;
import fr.bahi27.application.catalog.FakeCategorieMetierRepository;
import fr.bahi27.application.catalog.FakeProfilArtisanRepository;
import fr.bahi27.application.catalog.FakeSpecialiteRepository;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.user.AdresseCommand;
import fr.bahi27.application.user.AdresseService;
import fr.bahi27.application.user.FakeAdresseRepository;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.request.Offre;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OffreClientServiceTest {

  private static final Long CLIENT = 1L;
  private static final Long AUTRE_CLIENT = 2L;

  private FakeOffreRepository offreRepository;
  private FakeProfilArtisanRepository profilRepository;
  private OffreClientService service;
  private Long specialiteId;
  private Long demandeId;

  @BeforeEach
  void preparer() {
    offreRepository = new FakeOffreRepository();
    profilRepository = new FakeProfilArtisanRepository();
    FakeSpecialiteRepository specialites = new FakeSpecialiteRepository();
    specialiteId = specialites.sauvegarder(new Specialite(1L, "Fuite", null)).getId();
    AdresseService adresseService = new AdresseService(new FakeAdresseRepository());
    DemandeService demandeService =
        new DemandeService(
            new FakeDemandeRepository(),
            offreRepository,
            adresseService,
            new CatalogueService(new FakeCategorieMetierRepository(), specialites),
            new TransactionDirecte());
    service =
        new OffreClientService(
            demandeService,
            offreRepository,
            new ProfilArtisanService(profilRepository, specialites));
    Long adresseId =
        adresseService
            .ajouter(CLIENT, new AdresseCommand("1 rue A", "69001", "Lyon", "France", true))
            .getId();
    demandeId =
        demandeService
            .creer(
                CLIENT,
                new DemandeCommand(
                    specialiteId,
                    adresseId,
                    "Fuite",
                    "Desc",
                    1L,
                    2L,
                    NiveauUrgence.NORMALE,
                    Instant.now().plus(Duration.ofDays(3))))
            .getId();
  }

  @Test
  void les_offres_recues_portent_les_champs_publics_de_leur_artisan() {
    Long profilId = creerArtisan(30L, "10000000000008", "Plomberie Durand");
    offreRepository.sauvegarder(offre(profilId, 45_000L));

    PageResultat<OffreRecue> page = service.listerRecues(CLIENT, demandeId, new PageRequete(0, 20));

    assertEquals(1, page.total());
    OffreRecue recue = page.elements().getFirst();
    assertEquals(45_000L, recue.offre().getPrixProposeCentimes());
    assertEquals("Plomberie Durand", recue.artisan().nomAffichage());
    assertEquals(4000L, recue.artisan().tarifHoraireIndicatifCentimes());
    assertEquals("Lyon", recue.artisan().villeIntervention());
  }

  @Test
  void la_liste_est_paginee() {
    offreRepository.sauvegarder(offre(creerArtisan(30L, "10000000000008", "Premier"), 1L));
    offreRepository.sauvegarder(offre(creerArtisan(31L, "10000000000016", "Second"), 2L));

    PageResultat<OffreRecue> page = service.listerRecues(CLIENT, demandeId, new PageRequete(1, 1));

    assertEquals(2, page.total());
    assertEquals("Premier", page.elements().getFirst().artisan().nomAffichage());
  }

  @Test
  void les_offres_de_la_demande_d_un_autre_client_sont_introuvables() {
    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.listerRecues(AUTRE_CLIENT, demandeId, new PageRequete(0, 20)));
  }

  private Long creerArtisan(Long utilisateurId, String siret, String nom) {
    ProfilArtisan profil = new ProfilArtisan(utilisateurId, nom, siret, "Lyon", null);
    profil.ajouterSpecialite(specialiteId, 4000L, 2);
    return profilRepository.sauvegarder(profil).getId();
  }

  private Offre offre(Long profilId, Long prix) {
    return new Offre(
        demandeId,
        profilId,
        prix,
        null,
        2.0,
        Instant.now().plus(Duration.ofDays(5)),
        Instant.now());
  }
}
