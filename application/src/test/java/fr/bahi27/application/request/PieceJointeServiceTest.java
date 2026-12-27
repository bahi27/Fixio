package fr.bahi27.application.request;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import fr.bahi27.domain.common.Antivirus;
import fr.bahi27.domain.common.AntivirusIndisponibleException;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.PieceJointe;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PieceJointeServiceTest {

  private static final Long CLIENT = 1L;
  private static final Long AUTRE_CLIENT = 2L;
  private static final Long ARTISAN = 30L;
  private static final byte[] PNG = ImagesDeTest.png();

  private FakeDemandeRepository demandeRepository;
  private FakeOffreRepository offreRepository;
  private FakePieceJointeRepository pieceRepository;
  private FakeFileStorage stockage;
  private final FakeAntivirus antivirus = new FakeAntivirus();
  private FakeProfilArtisanRepository profilRepository;
  private DemandeService demandeService;
  private ProfilArtisanService profilArtisanService;
  private PieceJointeService service;
  private Long specialiteId;
  private Long demandeId;

  @BeforeEach
  void preparer() {
    demandeRepository = new FakeDemandeRepository();
    offreRepository = new FakeOffreRepository();
    pieceRepository = new FakePieceJointeRepository();
    stockage = new FakeFileStorage();
    profilRepository = new FakeProfilArtisanRepository();
    FakeSpecialiteRepository specialites = new FakeSpecialiteRepository();
    specialiteId = specialites.sauvegarder(new Specialite(1L, "Fuite", null)).getId();
    specialites.sauvegarder(new Specialite(2L, "Tableau", null));
    AdresseService adresseService = new AdresseService(new FakeAdresseRepository());
    TransactionDirecte transaction = new TransactionDirecte();
    demandeService =
        new DemandeService(
            demandeRepository,
            offreRepository,
            adresseService,
            new CatalogueService(
                new FakeCategorieMetierRepository(), specialites, new TransactionDirecte()),
            transaction);
    profilArtisanService =
        new ProfilArtisanService(
            profilRepository, specialites, numeroSiret -> ResultatAnnuaire.ACTIF);
    service =
        new PieceJointeService(
            demandeService,
            new DemandeArtisanService(demandeRepository, offreRepository, profilArtisanService),
            pieceRepository,
            stockage,
            transaction,
            antivirus);
    Long adresseId =
        adresseService
            .ajouter(CLIENT, new AdresseCommand("1 rue A", "69001", "Lyon", "France", true))
            .getId();
    demandeId = demandeService.creer(CLIENT, commande(adresseId)).getId();
  }

  @Test
  void une_image_est_enregistree_sous_une_cle_et_avec_le_type_de_son_contenu() throws IOException {
    PieceJointe piece = service.ajouter(CLIENT, demandeId, "photo.jpg", PNG);

    assertEquals("image/png", piece.getTypeMime());
    assertEquals("photo.jpg", piece.getNomFichier());
    FichierTelecharge fichier = service.telechargerPourClient(CLIENT, demandeId, piece.getId());
    assertArrayEquals(PNG, fichier.contenu().readAllBytes());
    assertEquals(1, service.lister(CLIENT, demandeId).size());
  }

  @Test
  void une_image_infectee_est_refusee_et_rien_n_est_stocke() {
    antivirus.infecter();

    RegleMetierException refus =
        assertThrows(
            RegleMetierException.class, () -> service.ajouter(CLIENT, demandeId, "photo.png", PNG));

    assertEquals(Antivirus.REFUSE, refus.getMessage());
    assertEquals(0, stockage.nombreFichiers());
    assertEquals(0, service.lister(CLIENT, demandeId).size());
  }

  @Test
  void un_antivirus_injoignable_refuse_l_envoi_sans_rien_stocker() {
    antivirus.mettreEnPanne();

    assertThrows(
        AntivirusIndisponibleException.class,
        () -> service.ajouter(CLIENT, demandeId, "photo.png", PNG));

    assertEquals(1, antivirus.analyses());
    assertEquals(0, stockage.nombreFichiers());
  }

  @Test
  void la_position_cachee_dans_une_photo_n_est_jamais_stockee() throws IOException {
    byte[] photo =
        ImagesDeTest.jpegAvecExif(ImagesDeTest.rougeEtBleu(16, 8), 6, ByteOrder.BIG_ENDIAN);

    PieceJointe piece = service.ajouter(CLIENT, demandeId, "photo.jpg", photo);

    byte[] stocke =
        service.telechargerPourClient(CLIENT, demandeId, piece.getId()).contenu().readAllBytes();
    assertEquals(piece.getTailleOctets(), stocke.length);
    assertFalse(new String(stocke, StandardCharsets.ISO_8859_1).contains(ImagesDeTest.SECRET_GPS));
  }

  @Test
  void un_texte_nomme_png_est_refuse_et_rien_n_est_stocke() {
    byte[] texte = "je ne suis pas une image".getBytes(StandardCharsets.UTF_8);

    assertThrows(
        RegleMetierException.class, () -> service.ajouter(CLIENT, demandeId, "image.png", texte));
    assertEquals(0, stockage.nombreFichiers());
    assertEquals(0, pieceRepository.trouverParDemande(demandeId).size());
  }

  @Test
  void un_fichier_vide_ou_trop_gros_est_refuse() {
    byte[] tropGros = Arrays.copyOf(PNG, (int) PieceJointe.TAILLE_MAX_OCTETS + 1);

    assertThrows(
        RegleMetierException.class, () -> service.ajouter(CLIENT, demandeId, "a.png", tropGros));
    assertThrows(
        RegleMetierException.class, () -> service.ajouter(CLIENT, demandeId, "a.png", null));
    assertEquals(0, stockage.nombreFichiers());
  }

  @Test
  void un_sixieme_fichier_est_refuse() {
    for (int i = 0; i < Demande.NOMBRE_MAX_PIECES_JOINTES; i++) {
      service.ajouter(CLIENT, demandeId, "photo" + i + ".png", PNG);
    }

    assertThrows(
        RegleMetierException.class, () -> service.ajouter(CLIENT, demandeId, "trop.png", PNG));
    assertEquals(5, stockage.nombreFichiers());
  }

  @Test
  void un_nom_hostile_est_nettoye() {
    PieceJointe piece = service.ajouter(CLIENT, demandeId, "../../etc/<b>passwd.png", PNG);

    assertEquals("_b_passwd.png", piece.getNomFichier());
  }

  @Test
  void une_panne_du_stockage_remonte_l_erreur() {
    stockage.mettreEnPanne();

    assertThrows(
        UncheckedIOException.class, () -> service.ajouter(CLIENT, demandeId, "a.png", PNG));
  }

  @Test
  void un_autre_client_ne_voit_ni_ne_modifie_les_pieces() {
    Long pieceId = service.ajouter(CLIENT, demandeId, "a.png", PNG).getId();

    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.ajouter(AUTRE_CLIENT, demandeId, "a.png", PNG));
    assertThrows(
        RessourceIntrouvableException.class, () -> service.lister(AUTRE_CLIENT, demandeId));
    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.telechargerPourClient(AUTRE_CLIENT, demandeId, pieceId));
    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.supprimer(AUTRE_CLIENT, demandeId, pieceId));
  }

  @Test
  void une_piece_d_une_autre_demande_est_introuvable() {
    Long pieceId = service.ajouter(CLIENT, demandeId, "a.png", PNG).getId();
    Long autreDemande =
        demandeService
            .creer(
                CLIENT,
                commande(demandeRepository.trouverParId(demandeId).orElseThrow().getAdresseId()))
            .getId();

    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.telechargerPourClient(CLIENT, autreDemande, pieceId));
  }

  @Test
  void supprimer_retire_la_ligne_et_le_fichier() {
    Long pieceId = service.ajouter(CLIENT, demandeId, "a.png", PNG).getId();

    service.supprimer(CLIENT, demandeId, pieceId);

    assertEquals(0, stockage.nombreFichiers());
    assertEquals(0, service.lister(CLIENT, demandeId).size());
  }

  @Test
  void hors_brouillon_on_ne_peut_ni_ajouter_ni_supprimer() {
    Long pieceId = service.ajouter(CLIENT, demandeId, "a.png", PNG).getId();
    demandeService.publier(CLIENT, demandeId);

    assertThrows(
        RegleMetierException.class, () -> service.ajouter(CLIENT, demandeId, "b.png", PNG));
    assertThrows(RegleMetierException.class, () -> service.supprimer(CLIENT, demandeId, pieceId));
  }

  @Test
  void un_artisan_verifie_de_la_specialite_telecharge_une_piece_d_une_demande_publiee()
      throws IOException {
    Long pieceId = service.ajouter(CLIENT, demandeId, "a.png", PNG).getId();
    demandeService.publier(CLIENT, demandeId);
    creerArtisan(ARTISAN, specialiteId, true);

    FichierTelecharge fichier = service.telechargerPourArtisan(ARTISAN, demandeId, pieceId);

    assertArrayEquals(PNG, fichier.contenu().readAllBytes());
    assertEquals(1, service.listerPourArtisan(ARTISAN, demandeId).size());
  }

  @Test
  void un_artisan_non_autorise_recoit_introuvable() {
    Long pieceId = service.ajouter(CLIENT, demandeId, "a.png", PNG).getId();

    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.telechargerPourArtisan(ARTISAN, demandeId, pieceId));
    demandeService.publier(CLIENT, demandeId);
    creerArtisan(ARTISAN, specialiteId, false);
    creerArtisan(31L, specialiteId + 1, true);

    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.telechargerPourArtisan(ARTISAN, demandeId, pieceId));
    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.telechargerPourArtisan(31L, demandeId, pieceId));
    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.telechargerPourArtisan(32L, 999L, pieceId));
  }

  @Test
  void apres_attribution_seul_l_artisan_retenu_telecharge() {
    Long pieceId = service.ajouter(CLIENT, demandeId, "a.png", PNG).getId();
    demandeService.publier(CLIENT, demandeId);
    Long retenu = creerArtisan(ARTISAN, specialiteId, true);
    creerArtisan(31L, specialiteId, true);
    attribuerA(retenu);

    service.telechargerPourArtisan(ARTISAN, demandeId, pieceId);
    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.telechargerPourArtisan(31L, demandeId, pieceId));
  }

  private void attribuerA(Long profilId) {
    Offre offre =
        new Offre(
            demandeId,
            profilId,
            10_000L,
            null,
            1.0,
            Instant.now().plus(Duration.ofDays(2)),
            Instant.now());
    offre.accepter(Instant.now());
    offreRepository.sauvegarder(offre);
    Demande demande = demandeRepository.trouverParId(demandeId).orElseThrow();
    demande.attribuer(Instant.now());
    demandeRepository.sauvegarder(demande);
  }

  private Long creerArtisan(Long utilisateurId, Long specialite, boolean verifie) {
    String siret = utilisateurId.equals(ARTISAN) ? "10000000000008" : "10000000000016";
    ProfilArtisan profil = new ProfilArtisan(utilisateurId, "Artisan", siret, "Lyon", null);
    profil.ajouterSpecialite(specialite, 4000L, 2);
    Long profilId = profilRepository.sauvegarder(profil).getId();
    if (verifie) {
      profilRepository.marquerVerifie(profilId);
    }
    return profilId;
  }

  private DemandeCommand commande(Long adresseId) {
    return new DemandeCommand(
        specialiteId,
        adresseId,
        "Fuite",
        "L'eau coule",
        10_000L,
        20_000L,
        NiveauUrgence.NORMALE,
        Instant.now().plus(Duration.ofDays(3)),
        null);
  }
}
