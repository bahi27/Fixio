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
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.StatutDemande;
import fr.bahi27.domain.request.StatutOffre;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OffreClientServiceTest {

  private static final Long CLIENT = 1L;
  private static final Long AUTRE_CLIENT = 2L;

  private FakeOffreRepository offreRepository;
  private FakeDemandeRepository demandeRepository;
  private TransactionDirecte transaction;
  private DemandeService demandeService;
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
    demandeRepository = new FakeDemandeRepository();
    transaction = new TransactionDirecte();
    demandeService =
        new DemandeService(
            demandeRepository,
            offreRepository,
            adresseService,
            new CatalogueService(
                new FakeCategorieMetierRepository(), specialites, new TransactionDirecte()),
            transaction);
    service =
        new OffreClientService(
            demandeService,
            demandeRepository,
            offreRepository,
            new ProfilArtisanService(
                profilRepository, specialites, numeroSiret -> ResultatAnnuaire.ACTIF),
            transaction);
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
                    Instant.now().plus(Duration.ofDays(3)),
                    null))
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

  @Test
  void accepter_attribue_la_demande_et_refuse_les_autres_offres_en_attente() {
    demandeService.publier(CLIENT, demandeId);
    Long retenue =
        offreRepository
            .sauvegarder(offre(creerArtisan(30L, "10000000000008", "Artisan A"), 1L))
            .getId();
    Long autre =
        offreRepository
            .sauvegarder(offre(creerArtisan(31L, "10000000000016", "Artisan B"), 2L))
            .getId();

    int transactionsAvant = transaction.nombreAppels();

    OffreAcceptee acceptee = service.accepter(CLIENT, demandeId, retenue);

    assertEquals(retenue, acceptee.offreId());
    assertEquals(CLIENT, acceptee.clientId());
    assertEquals(1L, acceptee.prixCentimes());
    assertEquals(StatutOffre.ACCEPTEE, statut(retenue));
    assertEquals(StatutOffre.REFUSEE, statut(autre));
    assertEquals(
        StatutDemande.ATTRIBUEE, demandeService.consulterSienne(CLIENT, demandeId).getStatut());
    assertEquals(transactionsAvant + 1, transaction.nombreAppels());
  }

  @Test
  void une_seconde_acceptation_est_refusee() {
    demandeService.publier(CLIENT, demandeId);
    Long premiere =
        offreRepository
            .sauvegarder(offre(creerArtisan(30L, "10000000000008", "Artisan A"), 1L))
            .getId();
    Long seconde =
        offreRepository
            .sauvegarder(offre(creerArtisan(31L, "10000000000016", "Artisan B"), 2L))
            .getId();
    service.accepter(CLIENT, demandeId, premiere);

    assertThrows(RegleMetierException.class, () -> service.accepter(CLIENT, demandeId, seconde));
    assertThrows(RegleMetierException.class, () -> service.accepter(CLIENT, demandeId, premiere));
  }

  @Test
  void une_offre_expiree_ne_s_accepte_pas_et_rien_ne_change() {
    demandeService.publier(CLIENT, demandeId);
    Instant passe = Instant.now().minus(Duration.ofDays(10));
    Long expiree =
        offreRepository
            .sauvegarder(
                new Offre(
                    null,
                    demandeId,
                    creerArtisan(30L, "10000000000008", "Artisan A"),
                    1L,
                    null,
                    1.0,
                    Instant.now().minusSeconds(1),
                    StatutOffre.EN_ATTENTE,
                    passe,
                    passe))
            .getId();

    assertThrows(RegleMetierException.class, () -> service.accepter(CLIENT, demandeId, expiree));
    assertEquals(StatutOffre.EN_ATTENTE, statut(expiree));
    assertEquals(
        StatutDemande.PUBLIEE, demandeService.consulterSienne(CLIENT, demandeId).getStatut());
  }

  @Test
  void accepter_sur_un_brouillon_est_refuse() {
    Long offreId =
        offreRepository
            .sauvegarder(offre(creerArtisan(30L, "10000000000008", "Artisan A"), 1L))
            .getId();

    assertThrows(RegleMetierException.class, () -> service.accepter(CLIENT, demandeId, offreId));
  }

  @Test
  void l_offre_d_une_autre_demande_ou_la_demande_d_autrui_sont_introuvables() {
    demandeService.publier(CLIENT, demandeId);
    Long offreId =
        offreRepository
            .sauvegarder(offre(creerArtisan(30L, "10000000000008", "Artisan A"), 1L))
            .getId();
    Offre ailleurs = offre(31L, 1L);
    Long autreDemande =
        offreRepository
            .sauvegarder(
                new Offre(
                    demandeId + 100,
                    31L,
                    1L,
                    null,
                    1.0,
                    ailleurs.getDateExpiration(),
                    Instant.now()))
            .getId();

    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.accepter(CLIENT, demandeId, autreDemande));
    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.accepter(AUTRE_CLIENT, demandeId, offreId));
    assertThrows(
        RessourceIntrouvableException.class, () -> service.accepter(CLIENT, demandeId, 999L));
  }

  private StatutOffre statut(Long offreId) {
    return offreRepository.trouverParId(offreId).orElseThrow().getStatut();
  }
}
