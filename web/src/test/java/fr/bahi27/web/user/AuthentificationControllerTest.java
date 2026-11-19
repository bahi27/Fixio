package fr.bahi27.web.user;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.application.user.ConnexionResultat;
import fr.bahi27.application.user.ConnexionService;
import fr.bahi27.application.user.InscriptionCommand;
import fr.bahi27.application.user.InscriptionService;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuthentificationControllerTest {

  private static final Instant CREE_LE = Instant.parse("2026-01-01T10:00:00Z");

  private Utilisateur utilisateur;
  private InscriptionServiceFixe inscriptionService;
  private AuthentificationController controleur;

  @BeforeEach
  void preparer() {
    utilisateur =
        new Utilisateur(
            7L,
            "jean@exemple.fr",
            "hache",
            "Dupont",
            "Jean",
            null,
            Role.CLIENT,
            StatutUtilisateur.ACTIF,
            CREE_LE,
            CREE_LE);
    inscriptionService = new InscriptionServiceFixe();
    controleur = new AuthentificationController(inscriptionService, new ConnexionServiceFixe());
  }

  @Test
  void inscrire_renvoie_la_vue_publique_de_l_utilisateur() {
    UtilisateurReponse reponse =
        controleur.inscrire(
            new InscriptionRequete(
                "jean@exemple.fr",
                "motdepasse-solide",
                "Dupont",
                "Jean",
                "0600000000",
                Role.CLIENT));

    assertThat(reponse.id()).isEqualTo(7L);
    assertThat(reponse.email()).isEqualTo("jean@exemple.fr");
    assertThat(reponse.role()).isEqualTo(Role.CLIENT);
    assertThat(reponse.statut()).isEqualTo(StatutUtilisateur.ACTIF);
    assertThat(reponse.creeLe()).isEqualTo(CREE_LE);
    assertThat(inscriptionService.commandeRecue.telephone()).isEqualTo("0600000000");
  }

  @Test
  void connecter_renvoie_le_jeton_et_l_utilisateur() {
    ConnexionReponse reponse =
        controleur.connecter(new ConnexionRequete("jean@exemple.fr", "motdepasse-solide"));

    assertThat(reponse.jeton()).isEqualTo("jeton-abc");
    assertThat(reponse.utilisateur().email()).isEqualTo("jean@exemple.fr");
  }

  @Test
  void la_requete_d_inscription_devient_une_commande() {
    InscriptionCommand commande =
        new InscriptionRequete(
                "jean@exemple.fr",
                "motdepasse-solide",
                "Dupont",
                "Jean",
                "0600000000",
                Role.ARTISAN)
            .versCommande();

    assertThat(commande.email()).isEqualTo("jean@exemple.fr");
    assertThat(commande.motDePasse()).isEqualTo("motdepasse-solide");
    assertThat(commande.nom()).isEqualTo("Dupont");
    assertThat(commande.prenom()).isEqualTo("Jean");
    assertThat(commande.telephone()).isEqualTo("0600000000");
    assertThat(commande.role()).isEqualTo(Role.ARTISAN);
  }

  private final class InscriptionServiceFixe extends InscriptionService {

    private InscriptionCommand commandeRecue;

    private InscriptionServiceFixe() {
      super(null, null);
    }

    @Override
    public Utilisateur inscrire(InscriptionCommand commande) {
      commandeRecue = commande;
      return utilisateur;
    }
  }

  private final class ConnexionServiceFixe extends ConnexionService {

    private ConnexionServiceFixe() {
      super(null, null, null, null);
    }

    @Override
    public ConnexionResultat connecter(String email, String motDePasse) {
      return new ConnexionResultat("jeton-abc", utilisateur);
    }
  }
}
