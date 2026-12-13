package fr.bahi27.application.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.application.catalog.FakeProfilArtisanRepository;
import fr.bahi27.application.catalog.FakeSpecialiteRepository;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.catalog.StatutVerification;
import fr.bahi27.domain.common.AccesInterditException;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.LieuDemande;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.request.StatutDemande;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DemandeArtisanServiceTest {

  private static final Long ARTISAN = 30L;
  private static final Long SPECIALITE = 1L;
  private static final Long AUTRE_SPECIALITE = 2L;

  private FakeDemandeRepository demandeRepository;
  private FakeProfilArtisanRepository profilRepository;
  private ProfilArtisanService profilArtisanService;
  private DemandeArtisanService service;

  @BeforeEach
  void preparer() {
    demandeRepository = new FakeDemandeRepository();
    profilRepository = new FakeProfilArtisanRepository();
    FakeSpecialiteRepository specialites = new FakeSpecialiteRepository();
    specialites.sauvegarder(new Specialite(1L, "Fuite", null));
    specialites.sauvegarder(new Specialite(1L, "Debouchage", null));
    profilArtisanService =
        new ProfilArtisanService(
            profilRepository, specialites, numeroSiret -> ResultatAnnuaire.ACTIF);
    service =
        new DemandeArtisanService(
            demandeRepository, new FakeOffreRepository(), profilArtisanService);
  }

  @Test
  void un_artisan_verifie_ne_voit_que_les_demandes_publiees_de_ses_specialites() {
    creerArtisan(true);
    Long visible = demande(SPECIALITE, StatutDemande.PUBLIEE);
    demande(AUTRE_SPECIALITE, StatutDemande.PUBLIEE);
    demande(SPECIALITE, StatutDemande.BROUILLON);

    PageResultat<Demande> page = service.listerPubliees(ARTISAN, new PageRequete(0, 20));

    assertEquals(1, page.total());
    assertEquals(visible, page.elements().getFirst().getId());
    assertEquals(visible, service.consulter(ARTISAN, visible).getId());
  }

  @Test
  void un_artisan_non_verifie_ou_sans_profil_recoit_acces_interdit() {
    assertThrows(
        AccesInterditException.class,
        () -> service.listerPubliees(ARTISAN, new PageRequete(0, 20)));
    creerArtisan(false);
    assertThrows(
        AccesInterditException.class,
        () -> service.listerPubliees(ARTISAN, new PageRequete(0, 20)));
  }

  @Test
  void une_demande_hors_de_portee_est_introuvable() {
    creerArtisan(true);
    Long autreSpecialite = demande(AUTRE_SPECIALITE, StatutDemande.PUBLIEE);
    Long brouillon = demande(SPECIALITE, StatutDemande.BROUILLON);

    assertThrows(
        RessourceIntrouvableException.class, () -> service.consulter(ARTISAN, autreSpecialite));
    assertThrows(RessourceIntrouvableException.class, () -> service.consulter(ARTISAN, brouillon));
    assertThrows(RessourceIntrouvableException.class, () -> service.consulter(ARTISAN, 999L));
  }

  private void creerArtisan(boolean verifie) {
    ProfilArtisan profil = new ProfilArtisan(ARTISAN, "Artisan", "10000000000008", "Lyon", null);
    profil.ajouterSpecialite(SPECIALITE, 4000L, 2);
    Long profilId = profilRepository.sauvegarder(profil).getId();
    if (verifie) {
      profilArtisanService.verifier(profilId, StatutVerification.VERIFIE);
    }
  }

  private Long demande(Long specialiteId, StatutDemande statut) {
    Instant maintenant = Instant.now();
    return demandeRepository
        .sauvegarder(
            new Demande(
                null,
                5L,
                specialiteId,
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
}
