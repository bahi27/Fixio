package fr.bahi27.application.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.application.catalog.CatalogueService;
import fr.bahi27.application.catalog.FakeCategorieMetierRepository;
import fr.bahi27.application.catalog.FakeSpecialiteRepository;
import fr.bahi27.application.user.AdresseCommand;
import fr.bahi27.application.user.AdresseService;
import fr.bahi27.application.user.FakeAdresseRepository;
import fr.bahi27.domain.catalog.CategorieMetier;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.QuotaAtteintException;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.StatutDemande;
import fr.bahi27.domain.request.StatutOffre;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DemandeServiceTest {

  private static final Long CLIENT = 1L;
  private static final Long AUTRE_CLIENT = 2L;

  private FakeDemandeRepository demandeRepository;
  private FakeOffreRepository offreRepository;
  private FakeAdresseRepository adresseRepository;
  private TransactionDirecte transaction;
  private AdresseService adresseService;
  private DemandeService demandeService;
  private Long specialiteId;
  private Long autreId;
  private Long adresseId;

  @BeforeEach
  void preparer() {
    demandeRepository = new FakeDemandeRepository();
    offreRepository = new FakeOffreRepository();
    adresseRepository = new FakeAdresseRepository();
    transaction = new TransactionDirecte();
    FakeSpecialiteRepository specialiteRepository = new FakeSpecialiteRepository();
    specialiteId = specialiteRepository.sauvegarder(new Specialite(1L, "Fuite", null)).getId();
    autreId =
        specialiteRepository
            .sauvegarder(
                Specialite.generaleDe(new CategorieMetier(9L, Specialite.AUTRE, null, null, null)))
            .getId();
    adresseService = new AdresseService(adresseRepository);
    CatalogueService catalogueService =
        new CatalogueService(
            new FakeCategorieMetierRepository(), specialiteRepository, new TransactionDirecte());
    demandeService =
        new DemandeService(
            demandeRepository, offreRepository, adresseService, catalogueService, transaction);
    adresseId = ajouterAdresse(CLIENT);
  }

  @Test
  void creer_copie_la_ville_et_le_code_postal_et_reste_en_brouillon() {
    Demande demande = demandeService.creer(CLIENT, commande(specialiteId, adresseId));

    assertEquals(StatutDemande.BROUILLON, demande.getStatut());
    assertEquals(CLIENT, demande.getClientId());
    assertEquals("Lyon", demande.getVille());
    assertEquals("69001", demande.getCodePostal());
    assertEquals(adresseId, demande.getAdresseId());
  }

  @Test
  void la_vingt_et_unieme_demande_ouverte_est_refusee_jusqu_a_une_annulation() {
    Long premiere = demandeService.creer(CLIENT, commande(specialiteId, adresseId)).getId();
    for (int i = 1; i < Demande.NOMBRE_MAX_OUVERTES; i++) {
      demandeService.creer(CLIENT, commande(specialiteId, adresseId));
    }

    assertThrows(
        QuotaAtteintException.class,
        () -> demandeService.creer(CLIENT, commande(specialiteId, adresseId)));
    demandeService.creer(AUTRE_CLIENT, commande(specialiteId, ajouterAdresse(AUTRE_CLIENT)));
    demandeService.annuler(CLIENT, premiere);
    demandeService.creer(CLIENT, commande(specialiteId, adresseId));
  }

  @Test
  void le_metier_autre_exige_une_precision() {
    for (String precision : new String[] {null, "  "}) {
      RegleMetierException erreur =
          assertThrows(
              RegleMetierException.class,
              () -> demandeService.creer(CLIENT, commande(autreId, adresseId, precision)));
      assertEquals("Precisez votre besoin", erreur.getMessage());
    }
  }

  @Test
  void le_metier_autre_garde_la_precision_nettoyee() {
    Demande demande =
        demandeService.creer(CLIENT, commande(autreId, adresseId, "  Poser une etagere "));

    assertEquals("Poser une etagere", demande.getPrecisionMetier());
  }

  @Test
  void la_precision_refuse_un_telephone_un_email_et_plus_de_cent_caracteres() {
    for (String precision : new String[] {"06 12 34 56 78", "moi@exemple.fr", "a".repeat(101)}) {
      assertThrows(
          RegleMetierException.class,
          () -> demandeService.creer(CLIENT, commande(autreId, adresseId, precision)));
    }
  }

  @Test
  void la_precision_est_ignoree_pour_un_metier_du_catalogue() {
    Demande demande =
        demandeService.creer(CLIENT, commande(specialiteId, adresseId, "Texte en trop"));

    assertNull(demande.getPrecisionMetier());
  }

  @Test
  void creer_refuse_une_specialite_inconnue() {
    assertThrows(
        RegleMetierException.class, () -> demandeService.creer(CLIENT, commande(999L, adresseId)));
  }

  @Test
  void creer_avec_l_adresse_d_un_autre_client_repond_introuvable() {
    Long adresseAutrui = ajouterAdresse(AUTRE_CLIENT);

    assertThrows(
        RessourceIntrouvableException.class,
        () -> demandeService.creer(CLIENT, commande(specialiteId, adresseAutrui)));
  }

  @Test
  void modifier_met_a_jour_le_brouillon_dans_une_transaction() {
    Long id = demandeService.creer(CLIENT, commande(specialiteId, adresseId)).getId();
    Long autreAdresse = ajouterAdresse(CLIENT);

    Demande modifiee =
        demandeService.modifier(CLIENT, id, commandeAvecTitre("Nouveau titre", autreAdresse));

    assertEquals("Nouveau titre", modifiee.getTitre());
    assertEquals(autreAdresse, modifiee.getAdresseId());
    assertEquals(1, transaction.nombreAppels());
  }

  @Test
  void la_demande_d_un_autre_client_est_introuvable_pour_toute_operation() {
    Long id =
        demandeService.creer(AUTRE_CLIENT, commande(specialiteId, ajouterAdresse(2L))).getId();

    assertThrows(
        RessourceIntrouvableException.class, () -> demandeService.consulterSienne(CLIENT, id));
    assertThrows(
        RessourceIntrouvableException.class,
        () -> demandeService.modifier(CLIENT, id, commande(specialiteId, adresseId)));
    assertThrows(RessourceIntrouvableException.class, () -> demandeService.publier(CLIENT, id));
    assertThrows(RessourceIntrouvableException.class, () -> demandeService.annuler(CLIENT, id));
    assertThrows(
        RessourceIntrouvableException.class, () -> demandeService.consulterSienne(CLIENT, 999L));
  }

  @Test
  void publier_rend_la_demande_publiee() {
    Long id = demandeService.creer(CLIENT, commande(specialiteId, adresseId)).getId();

    Demande publiee = demandeService.publier(CLIENT, id);

    assertEquals(StatutDemande.PUBLIEE, publiee.getStatut());
    assertEquals(StatutDemande.PUBLIEE, demandeService.consulterSienne(CLIENT, id).getStatut());
  }

  @Test
  void publier_refuse_si_l_adresse_a_ete_supprimee() {
    Long id = demandeService.creer(CLIENT, commande(specialiteId, adresseId)).getId();
    adresseRepository.trouverParId(adresseId).orElseThrow().supprimer(Instant.now());

    assertThrows(RessourceIntrouvableException.class, () -> demandeService.publier(CLIENT, id));
    assertEquals(StatutDemande.BROUILLON, demandeService.consulterSienne(CLIENT, id).getStatut());
  }

  @Test
  void modifier_une_demande_publiee_est_refuse() {
    Long id = demandeService.creer(CLIENT, commande(specialiteId, adresseId)).getId();
    demandeService.publier(CLIENT, id);

    assertThrows(
        RegleMetierException.class,
        () -> demandeService.modifier(CLIENT, id, commande(specialiteId, adresseId)));
  }

  @Test
  void annuler_un_brouillon_ne_touche_a_aucune_offre() {
    Long id = demandeService.creer(CLIENT, commande(specialiteId, adresseId)).getId();

    Demande annulee = demandeService.annuler(CLIENT, id);

    assertEquals(StatutDemande.ANNULEE, annulee.getStatut());
  }

  @Test
  void annuler_une_demande_publiee_refuse_seulement_ses_offres_en_attente() {
    Long id = demandeService.creer(CLIENT, commande(specialiteId, adresseId)).getId();
    demandeService.publier(CLIENT, id);
    Long enAttente = offreRepository.sauvegarder(offre(id, 10L)).getId();
    Offre retiree = offreRepository.sauvegarder(offre(id, 11L));
    retiree.retirer(Instant.now());
    offreRepository.sauvegarder(retiree);
    Long autreDemande = offreRepository.sauvegarder(offre(id + 100, 12L)).getId();

    demandeService.annuler(CLIENT, id);

    assertEquals(StatutOffre.REFUSEE, statut(enAttente));
    assertEquals(StatutOffre.RETIREE, statut(retiree.getId()));
    assertEquals(StatutOffre.EN_ATTENTE, statut(autreDemande));
  }

  @Test
  void annuler_deux_fois_est_refuse() {
    Long id = demandeService.creer(CLIENT, commande(specialiteId, adresseId)).getId();
    demandeService.annuler(CLIENT, id);

    assertThrows(RegleMetierException.class, () -> demandeService.annuler(CLIENT, id));
  }

  @Test
  void lister_ne_rend_que_les_demandes_du_client_paginees() {
    demandeService.creer(CLIENT, commande(specialiteId, adresseId));
    demandeService.creer(CLIENT, commande(specialiteId, adresseId));
    demandeService.creer(AUTRE_CLIENT, commande(specialiteId, ajouterAdresse(AUTRE_CLIENT)));

    PageResultat<Demande> page = demandeService.listerSiennes(CLIENT, null, new PageRequete(0, 1));

    assertEquals(2, page.total());
    assertEquals(1, page.elements().size());
    assertEquals(CLIENT, page.elements().getFirst().getClientId());
  }

  private StatutOffre statut(Long offreId) {
    return offreRepository.trouverParId(offreId).orElseThrow().getStatut();
  }

  private Long ajouterAdresse(Long utilisateurId) {
    return adresseService
        .ajouter(utilisateurId, new AdresseCommand("1 rue A", "69001", "Lyon", "France", false))
        .getId();
  }

  private static Offre offre(Long demandeId, Long artisanId) {
    return new Offre(
        demandeId,
        artisanId,
        10_000L,
        null,
        2.0,
        Instant.now().plus(Duration.ofDays(5)),
        Instant.now());
  }

  private static DemandeCommand commande(Long specialiteId, Long adresseId) {
    return commande(specialiteId, adresseId, null);
  }

  private static DemandeCommand commande(Long specialiteId, Long adresseId, String precision) {
    return new DemandeCommand(
        specialiteId,
        adresseId,
        "Fuite sous l'evier",
        "L'eau coule",
        10_000L,
        20_000L,
        NiveauUrgence.NORMALE,
        Instant.now().plus(Duration.ofDays(3)),
        precision);
  }

  private DemandeCommand commandeAvecTitre(String titre, Long adresseId) {
    return new DemandeCommand(
        specialiteId,
        adresseId,
        titre,
        "L'eau coule",
        10_000L,
        20_000L,
        NiveauUrgence.URGENTE,
        Instant.now().plus(Duration.ofDays(3)),
        null);
  }
}
