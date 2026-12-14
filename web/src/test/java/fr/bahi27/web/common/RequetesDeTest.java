package fr.bahi27.web.common;

import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import java.time.Instant;
import org.springframework.mock.web.MockHttpServletRequest;

/** Requetes deja authentifiees, comme apres le passage de la chaine de securite. */
public final class RequetesDeTest {

  private RequetesDeTest() {}

  public static MockHttpServletRequest de(Long utilisateurId, Role role) {
    MockHttpServletRequest requete = new MockHttpServletRequest();
    requete.setRemoteAddr("192.0.2.1");
    requete.setAttribute(
        UtilisateurCourant.ATTRIBUT_UTILISATEUR,
        new Utilisateur(
            utilisateurId,
            "compte" + utilisateurId + "@exemple.fr",
            "hache",
            "Nom",
            "Prenom",
            null,
            role,
            StatutUtilisateur.ACTIF,
            Instant.now(),
            Instant.now()));
    return requete;
  }
}
