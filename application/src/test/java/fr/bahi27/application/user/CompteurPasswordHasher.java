package fr.bahi27.application.user;

import fr.bahi27.domain.user.PasswordHasher;

/**
 * Hachage factice qui compte ses calculs.
 *
 * <p>Sert a prouver que la connexion fournit le meme travail, que l'email existe ou non.
 */
public class CompteurPasswordHasher implements PasswordHasher {

  private int appelsCorrespond;

  @Override
  public String hacher(String motDePasse) {
    return "hache:" + motDePasse;
  }

  @Override
  public boolean correspond(String motDePasse, String motDePasseHash) {
    appelsCorrespond++;
    return motDePasseHash != null && motDePasseHash.equals(hacher(motDePasse));
  }

  public int appelsCorrespond() {
    return appelsCorrespond;
  }

  public void reinitialiser() {
    appelsCorrespond = 0;
  }
}
