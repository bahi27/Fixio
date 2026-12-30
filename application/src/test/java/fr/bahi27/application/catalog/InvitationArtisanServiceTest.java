package fr.bahi27.application.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.application.notification.FauxCourriel;
import fr.bahi27.application.notification.NotificationsDeTest;
import fr.bahi27.application.request.TransactionDirecte;
import fr.bahi27.application.user.ConfirmationEmailService;
import fr.bahi27.application.user.EmissionJetonCourriel;
import fr.bahi27.application.user.FakeJetonCourrielRepository;
import fr.bahi27.application.user.FakeJetonRepository;
import fr.bahi27.application.user.FakePasswordHasher;
import fr.bahi27.application.user.FakeUtilisateurRepository;
import fr.bahi27.application.user.InscriptionService;
import fr.bahi27.domain.catalog.CategorieMetier;
import fr.bahi27.domain.catalog.InvitationArtisan;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.Specialite;
import fr.bahi27.domain.catalog.StatutVerification;
import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InvitationArtisanServiceTest {

  private static final String SIRET = "10000000000008";
  private static final Long PLOMBERIE = 1L;
  private static final Long AUTRE = 2L;

  private final FakeInvitationArtisanRepository invitations = new FakeInvitationArtisanRepository();
  private final FakeProfilArtisanRepository profils = new FakeProfilArtisanRepository();
  private final FakeUtilisateurRepository utilisateurs = new FakeUtilisateurRepository();
  private final FakeJetonRepository jetons = new FakeJetonRepository();
  private final FauxCourriel courriel = new FauxCourriel();
  private InvitationArtisanService service;

  @BeforeEach
  void preparer() {
    FakeSpecialiteRepository specialites = new FakeSpecialiteRepository();
    specialites.sauvegarder(new Specialite(1L, "Plomberie", null));
    specialites.sauvegarder(
        Specialite.generaleDe(new CategorieMetier(9L, Specialite.AUTRE, null, null, null)));
    TransactionDirecte transaction = new TransactionDirecte();
    ConfirmationEmailService confirmation =
        new ConfirmationEmailService(
            utilisateurs,
            new EmissionJetonCourriel(new FakeJetonCourrielRepository(), jetons),
            courriel,
            NotificationsDeTest.LIENS,
            transaction);
    service =
        new InvitationArtisanService(
            invitations,
            new ProfilArtisanService(profils, specialites, siret -> ResultatAnnuaire.ACTIF),
            new InscriptionService(utilisateurs, new FakePasswordHasher(), confirmation),
            confirmation,
            jetons,
            NotificationsDeTest.LIENS,
            transaction);
  }

  @Test
  void le_lien_montre_la_fiche_preparee_sans_creer_de_compte() {
    InvitationArtisan fiche = service.consulter(inviter(PLOMBERIE));

    assertEquals("Plomberie Durand", fiche.nomAffichage());
    assertEquals("0611223344", fiche.telephone());
    assertTrue(utilisateurs.trouverParEmail("durand@exemple.fr").isEmpty());
  }

  @Test
  void accepter_cree_le_compte_et_le_profil_a_verifier_et_envoie_l_email_de_confirmation() {
    service.accepter(inviter(PLOMBERIE), acceptation());

    Long compte = utilisateurs.trouverParEmail("durand@exemple.fr").orElseThrow().getId();
    ProfilArtisan profil = profils.trouverParUtilisateur(compte).orElseThrow();
    assertEquals(StatutVerification.EN_ATTENTE, profil.getStatutVerification());
    assertEquals(PLOMBERIE, profil.getSpecialites().getFirst().getSpecialiteId());
    assertEquals("durand@exemple.fr", courriel.dernier().destinataire());
  }

  @Test
  void un_lien_ne_sert_qu_une_fois() {
    String jeton = inviter(PLOMBERIE);
    service.accepter(jeton, acceptation());

    verifierLienInvalide(jeton);
  }

  @Test
  void une_nouvelle_invitation_remplace_l_ancienne() {
    String ancien = inviter(PLOMBERIE);
    String nouveau = inviter(PLOMBERIE);

    verifierLienInvalide(ancien);
    assertEquals(SIRET, service.consulter(nouveau).numeroSiret());
  }

  @Test
  void un_lien_expire_est_refuse() {
    invitations.sauvegarder(
        new InvitationArtisan(
            null,
            jetons.empreinte("perime"),
            SIRET,
            "0611223344",
            "Plomberie Durand",
            "Lyon",
            PLOMBERIE,
            Instant.now()));

    verifierLienInvalide("perime");
  }

  @Test
  void on_n_invite_pas_un_artisan_deja_inscrit() {
    service.accepter(inviter(PLOMBERIE), acceptation());

    assertThrows(RegleMetierException.class, () -> inviter(PLOMBERIE));
  }

  @Test
  void on_n_invite_pas_pour_le_metier_autre() {
    assertThrows(RegleMetierException.class, () -> inviter(AUTRE));
  }

  private void verifierLienInvalide(String jeton) {
    RegleMetierException refus =
        assertThrows(RegleMetierException.class, () -> service.consulter(jeton));
    assertEquals(InvitationArtisanService.LIEN_INVALIDE, refus.getMessage());
  }

  private String inviter(Long specialiteId) {
    String lien =
        service
            .inviter(
                new InvitationCommand(
                    SIRET, "0611223344", "Plomberie Durand", "Lyon", specialiteId))
            .lien();
    return lien.substring(lien.indexOf("#jeton=") + "#jeton=".length());
  }

  private static AcceptationInvitationCommand acceptation() {
    return new AcceptationInvitationCommand(
        "durand@exemple.fr", "motdepasse-solide", "Durand", "Luc", 4500L, 3);
  }
}
