package fr.bahi27.application.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.application.catalog.FakeProfilArtisanRepository;
import fr.bahi27.application.catalog.FakeSpecialiteRepository;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.notification.FauxCourriel;
import fr.bahi27.application.notification.NotificationsDeTest;
import fr.bahi27.application.user.FakeUtilisateurRepository;
import fr.bahi27.domain.catalog.MoyenPaiement;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.common.AccesInterditException;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.QuotaAtteintException;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.LieuDemande;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.StatutDemande;
import fr.bahi27.domain.request.StatutOffre;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OffreArtisanServiceTest {

  private static final Long ARTISAN = 30L;
  private static final Long AUTRE_ARTISAN = 31L;
  private static final Long SPECIALITE = 1L;

  private FakeDemandeRepository demandeRepository;
  private FakeOffreRepository offreRepository;
  private FakeProfilArtisanRepository profilRepository;
  private ProfilArtisanService profilArtisanService;
  private TransactionDirecte transaction;
  private OffreArtisanService service;
  private final FakeUtilisateurRepository utilisateurs = new FakeUtilisateurRepository();
  private final FauxCourriel courriel = new FauxCourriel();

  @BeforeEach
  void preparer() {
    demandeRepository = new FakeDemandeRepository();
    offreRepository = new FakeOffreRepository();
    profilRepository = new FakeProfilArtisanRepository();
    FakeSpecialiteRepository specialites = new FakeSpecialiteRepository();
    specialites.sauvegarder(new Specialite(1L, "Fuite", null));
    specialites.sauvegarder(new Specialite(1L, "Debouchage", null));
    profilArtisanService =
        new ProfilArtisanService(
            profilRepository, specialites, numeroSiret -> ResultatAnnuaire.ACTIF);
    transaction = new TransactionDirecte();
    service =
        new OffreArtisanService(
            new DemandeArtisanService(demandeRepository, offreRepository, profilArtisanService),
            offreRepository,
            transaction,
            NotificationsDeTest.avec(utilisateurs, profilRepository, courriel));
  }

  @Test
  void un_artisan_verifie_propose_une_offre_en_attente_sur_une_demande_publiee() {
    Long profilId = creerArtisan(ARTISAN, true);
    Long demandeId = demande(StatutDemande.PUBLIEE);

    Offre offre = service.proposer(ARTISAN, demandeId, commande(45_000L));

    assertEquals(StatutOffre.EN_ATTENTE, offre.getStatut());
    assertEquals(profilId, offre.getArtisanId());
    assertEquals(demandeId, offre.getDemandeId());
    assertEquals(1, transaction.nombreAppels());
  }

  @Test
  void sans_moyen_de_paiement_choisi_l_artisan_ne_peut_pas_proposer_d_offre() {
    Long profilId = creerArtisan(ARTISAN, true);
    ProfilArtisan profil = profilRepository.trouverParId(profilId).orElseThrow();
    profil.choisirMoyensPaiement(List.of());
    profilRepository.sauvegarder(profil);
    Long demandeId = demande(StatutDemande.PUBLIEE);

    RegleMetierException refus =
        assertThrows(
            RegleMetierException.class,
            () -> service.proposer(ARTISAN, demandeId, commande(45_000L)));
    assertEquals(OffreArtisanService.SANS_MOYEN_PAIEMENT, refus.getMessage());
  }

  @Test
  void le_client_a_l_adresse_confirmee_est_prevenu_de_l_offre() {
    Instant maintenant = Instant.now();
    utilisateurs.sauvegarder(
        new Utilisateur(
            5L,
            "client@exemple.fr",
            "hash",
            "Nom",
            "Prenom",
            null,
            Role.CLIENT,
            StatutUtilisateur.ACTIF,
            maintenant,
            maintenant,
            0,
            null,
            maintenant));
    creerArtisan(ARTISAN, true);
    Long demandeId = demande(StatutDemande.PUBLIEE);

    service.proposer(ARTISAN, demandeId, commande(45_000L));

    assertEquals("client@exemple.fr", courriel.dernier().destinataire());
  }

  @Test
  void un_artisan_non_verifie_ou_sans_profil_ne_propose_rien() {
    Long demandeId = demande(StatutDemande.PUBLIEE);

    assertThrows(
        AccesInterditException.class, () -> service.proposer(ARTISAN, demandeId, commande(1L)));
    creerArtisan(ARTISAN, false);
    assertThrows(
        AccesInterditException.class, () -> service.proposer(ARTISAN, demandeId, commande(1L)));
  }

  @Test
  void une_demande_hors_de_portee_est_introuvable() {
    creerArtisan(ARTISAN, true);
    Long brouillon = demande(StatutDemande.BROUILLON);

    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.proposer(ARTISAN, brouillon, commande(1L)));
  }

  @Test
  void une_seconde_offre_meme_apres_retrait_est_refusee() {
    creerArtisan(ARTISAN, true);
    Long demandeId = demande(StatutDemande.PUBLIEE);
    Long offreId = service.proposer(ARTISAN, demandeId, commande(1L)).getId();

    assertThrows(
        RegleMetierException.class, () -> service.proposer(ARTISAN, demandeId, commande(2L)));
    service.retirer(ARTISAN, offreId);
    assertThrows(
        RegleMetierException.class, () -> service.proposer(ARTISAN, demandeId, commande(2L)));
  }

  @Test
  void la_cinquante_et_unieme_offre_en_attente_est_refusee_jusqu_a_un_retrait() {
    creerArtisan(ARTISAN, true);
    Long premiere = service.proposer(ARTISAN, demande(StatutDemande.PUBLIEE), commande(1L)).getId();
    for (int i = 1; i < Offre.NOMBRE_MAX_EN_ATTENTE; i++) {
      service.proposer(ARTISAN, demande(StatutDemande.PUBLIEE), commande(1L));
    }
    Long deTrop = demande(StatutDemande.PUBLIEE);

    assertThrows(
        QuotaAtteintException.class, () -> service.proposer(ARTISAN, deTrop, commande(1L)));
    service.retirer(ARTISAN, premiere);
    service.proposer(ARTISAN, deTrop, commande(1L));
  }

  @Test
  void les_regles_de_l_offre_s_appliquent() {
    creerArtisan(ARTISAN, true);
    Long demandeId = demande(StatutDemande.PUBLIEE);

    assertThrows(
        RegleMetierException.class, () -> service.proposer(ARTISAN, demandeId, commande(0L)));
    assertThrows(
        RegleMetierException.class,
        () -> service.proposer(ARTISAN, demandeId, commande(Offre.PRIX_MAX_CENTIMES + 1)));
  }

  @Test
  void modifier_puis_retirer_son_offre() {
    creerArtisan(ARTISAN, true);
    Long offreId = service.proposer(ARTISAN, demande(StatutDemande.PUBLIEE), commande(1L)).getId();

    assertEquals(500L, service.modifier(ARTISAN, offreId, commande(500L)).getPrixProposeCentimes());
    assertEquals(StatutOffre.RETIREE, service.retirer(ARTISAN, offreId).getStatut());
    assertThrows(
        RegleMetierException.class, () -> service.modifier(ARTISAN, offreId, commande(9L)));
    assertThrows(RegleMetierException.class, () -> service.retirer(ARTISAN, offreId));
  }

  @Test
  void l_offre_d_un_autre_artisan_est_introuvable() {
    creerArtisan(ARTISAN, true);
    creerArtisan(AUTRE_ARTISAN, true);
    Long offreId = service.proposer(ARTISAN, demande(StatutDemande.PUBLIEE), commande(1L)).getId();

    assertThrows(
        RessourceIntrouvableException.class,
        () -> service.modifier(AUTRE_ARTISAN, offreId, commande(2L)));
    assertThrows(
        RessourceIntrouvableException.class, () -> service.retirer(AUTRE_ARTISAN, offreId));
    assertThrows(RessourceIntrouvableException.class, () -> service.retirer(ARTISAN, 999L));
  }

  @Test
  void lister_rend_ses_offres_paginees_et_rien_sans_profil() {
    creerArtisan(ARTISAN, true);
    service.proposer(ARTISAN, demande(StatutDemande.PUBLIEE), commande(1L));
    service.proposer(ARTISAN, demande(StatutDemande.PUBLIEE), commande(2L));

    PageResultat<Offre> page = service.listerSiennes(ARTISAN, null, new PageRequete(0, 1));

    assertEquals(2, page.total());
    assertEquals(2L, page.elements().getFirst().getPrixProposeCentimes());
    assertEquals(0, service.listerSiennes(AUTRE_ARTISAN, null, new PageRequete(0, 20)).total());
  }

  private Long creerArtisan(Long utilisateurId, boolean verifie) {
    String siret = utilisateurId.equals(ARTISAN) ? "10000000000008" : "10000000000016";
    ProfilArtisan profil = new ProfilArtisan(utilisateurId, "Artisan", siret, "Lyon", null);
    profil.ajouterSpecialite(SPECIALITE, 4000L, 2);
    profil.choisirMoyensPaiement(List.of(MoyenPaiement.VIREMENT));
    Long profilId = profilRepository.sauvegarder(profil).getId();
    if (verifie) {
      profilRepository.marquerVerifie(profilId);
    }
    return profilId;
  }

  private Long demande(StatutDemande statut) {
    Instant maintenant = Instant.now();
    return demandeRepository
        .sauvegarder(
            new Demande(
                null,
                5L,
                SPECIALITE,
                new LieuDemande(1L, "69001", "Lyon"),
                "Titre",
                "Description",
                1L,
                2L,
                NiveauUrgence.NORMALE,
                maintenant.plus(Duration.ofDays(2)),
                statut,
                maintenant,
                maintenant))
        .getId();
  }

  private static OffreCommand commande(Long prix) {
    return new OffreCommand(prix, "Remplacement", 2.0, Instant.now().plus(Duration.ofDays(7)));
  }
}
