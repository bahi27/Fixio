package fr.bahi27.application.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.user.Jeton;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProfilServiceTest {

  private FakeUtilisateurRepository utilisateurRepository;
  private FakeJetonRepository jetonRepository;
  private ProfilService profilService;
  private Utilisateur utilisateur;

  @BeforeEach
  void preparer() {
    utilisateurRepository = new FakeUtilisateurRepository();
    jetonRepository = new FakeJetonRepository();
    profilService = new ProfilService(utilisateurRepository, jetonRepository);
    utilisateur =
        utilisateurRepository.sauvegarder(
            new Utilisateur("jean@exemple.fr", "hache", "Dupont", "Jean", null, Role.CLIENT));
  }

  @Test
  void consulte_le_profil() {
    assertEquals("jean@exemple.fr", profilService.consulter(utilisateur.getId()).getEmail());
  }

  @Test
  void refuse_un_utilisateur_inconnu() {
    assertThrows(RessourceIntrouvableException.class, () -> profilService.consulter(999L));
  }

  @Test
  void modifie_l_identite_en_gardant_l_email_ecrit_autrement() {
    Utilisateur modifie =
        profilService.modifier(
            utilisateur.getId(),
            new ModificationProfilCommand(" Jean@Exemple.FR ", "Martin", "Alice", "0600000000"));

    assertEquals("jean@exemple.fr", modifie.getEmail());
    assertEquals("Martin", modifie.getNom());
    assertEquals("Alice", modifie.getPrenom());
    assertEquals("0600000000", modifie.getTelephone());
  }

  @Test
  void ne_change_pas_l_email_sans_mot_de_passe_ni_confirmation() {
    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class,
            () ->
                profilService.modifier(
                    utilisateur.getId(),
                    new ModificationProfilCommand("autre@exemple.fr", "Dupont", "Jean", null)));

    assertEquals(ProfilService.EMAIL_PAR_CONFIRMATION, erreur.getMessage());
    assertEquals(
        "jean@exemple.fr", utilisateurRepository.retrouver(utilisateur.getId()).getEmail());
  }

  @Test
  void accepte_de_garder_son_propre_email() {
    Utilisateur modifie =
        profilService.modifier(
            utilisateur.getId(),
            new ModificationProfilCommand("jean@exemple.fr", "Dupont", "Jean", "0700000000"));

    assertEquals("0700000000", modifie.getTelephone());
  }

  @Test
  void desactive_le_compte_et_revoque_ses_jetons() {
    jetonRepository.sauvegarder(
        new Jeton(
            null,
            utilisateur.getId(),
            "empreinte:jeton-actif",
            Instant.now(),
            Instant.now().plusSeconds(3600),
            null));

    profilService.desactiver(utilisateur.getId());

    assertEquals(
        StatutUtilisateur.DESACTIVE,
        utilisateurRepository.retrouver(utilisateur.getId()).getStatut());
    assertTrue(jetonRepository.trouverParEmpreinte("empreinte:jeton-actif").isEmpty());
  }

  @Test
  void refuse_de_desactiver_un_utilisateur_inconnu() {
    assertThrows(RessourceIntrouvableException.class, () -> profilService.desactiver(999L));
  }
}
