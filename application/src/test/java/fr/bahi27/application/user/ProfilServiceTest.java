package fr.bahi27.application.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProfilServiceTest {

  private FakeUtilisateurRepository utilisateurRepository;
  private ProfilService profilService;
  private Utilisateur utilisateur;

  @BeforeEach
  void preparer() {
    utilisateurRepository = new FakeUtilisateurRepository();
    profilService = new ProfilService(utilisateurRepository);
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
    assertThrows(RegleMetierException.class, () -> profilService.consulter(999L));
  }

  @Test
  void modifie_l_email_et_l_identite() {
    Utilisateur modifie =
        profilService.modifier(
            utilisateur.getId(),
            new ModificationProfilCommand(
                " Nouvelle.Adresse@Exemple.FR ", "Martin", "Alice", "0600000000"));

    assertEquals("nouvelle.adresse@exemple.fr", modifie.getEmail());
    assertEquals("Martin", modifie.getNom());
    assertEquals("Alice", modifie.getPrenom());
    assertEquals("0600000000", modifie.getTelephone());
  }

  @Test
  void refuse_l_email_d_un_autre_utilisateur() {
    utilisateurRepository.sauvegarder(
        new Utilisateur("deja.pris@exemple.fr", "hache", "Martin", "Alice", null, Role.CLIENT));

    RegleMetierException erreur =
        assertThrows(
            RegleMetierException.class,
            () ->
                profilService.modifier(
                    utilisateur.getId(),
                    new ModificationProfilCommand("deja.pris@exemple.fr", "Dupont", "Jean", null)));

    assertEquals("Cet email est deja utilise", erreur.getMessage());
  }

  @Test
  void accepte_de_garder_son_propre_email() {
    Utilisateur modifie =
        profilService.modifier(
            utilisateur.getId(),
            new ModificationProfilCommand("jean@exemple.fr", "Dupont", "Jean", "0700000000"));

    assertEquals("0700000000", modifie.getTelephone());
  }
}
