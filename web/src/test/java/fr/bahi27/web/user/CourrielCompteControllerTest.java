package fr.bahi27.web.user;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.application.user.ChangementEmailService;
import fr.bahi27.application.user.ConfirmationEmailService;
import fr.bahi27.application.user.MotDePasseOublieService;
import fr.bahi27.domain.user.Role;
import fr.bahi27.web.common.RequetesDeTest;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CourrielCompteControllerTest {

  private final List<String> appels = new ArrayList<>();
  private final CourrielCompteController controleur =
      new CourrielCompteController(new OublieFixe(), new ConfirmationFixe(), new ChangementFixe());

  @Test
  void chaque_route_transmet_son_corps_au_service() {
    controleur.demanderReinitialisation(new MotDePasseOublieRequete("a@exemple.fr"));
    controleur.reinitialiser(new ReinitialisationRequete("j1", "nouveau-mot-de-passe"));
    controleur.confirmer(new ConfirmationEmailRequete("j2"));

    assertThat(appels)
        .containsExactly(
            "demander:a@exemple.fr", "reinitialiser:j1:nouveau-mot-de-passe", "confirmer:j2");
  }

  @Test
  void le_renvoi_vise_l_utilisateur_connecte() {
    controleur.renvoyerConfirmation(RequetesDeTest.de(9L, Role.CLIENT));

    assertThat(appels).containsExactly("envoyer:9");
  }

  @Test
  void le_changement_d_adresse_vise_l_utilisateur_connecte() {
    controleur.changerEmail(
        RequetesDeTest.de(9L, Role.CLIENT), new ChangementEmailRequete("n@exemple.fr", "secret"));

    assertThat(appels).containsExactly("changer:9:n@exemple.fr");
  }

  private final class ChangementFixe extends ChangementEmailService {
    private ChangementFixe() {
      super(null, null, null, null, null, null);
    }

    @Override
    public void demander(Long utilisateurId, String nouvelEmail, String motDePasse) {
      appels.add("changer:" + utilisateurId + ":" + nouvelEmail);
    }
  }

  private final class OublieFixe extends MotDePasseOublieService {
    private OublieFixe() {
      super(null, null, null, null, null, null, null);
    }

    @Override
    public void demander(String email) {
      appels.add("demander:" + email);
    }

    @Override
    public void reinitialiser(String jeton, String motDePasse) {
      appels.add("reinitialiser:" + jeton + ":" + motDePasse);
    }
  }

  private final class ConfirmationFixe extends ConfirmationEmailService {
    private ConfirmationFixe() {
      super(null, null, null, null, null);
    }

    @Override
    public void envoyer(Long utilisateurId) {
      appels.add("envoyer:" + utilisateurId);
    }

    @Override
    public void confirmer(String jeton) {
      appels.add("confirmer:" + jeton);
    }
  }
}
