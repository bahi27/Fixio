package fr.bahi27.web.common;

import fr.bahi27.domain.user.PasswordHasher;

/** Hachage reversible pour les tests : "hache:<mot de passe>". */
public class FakePasswordHasher implements PasswordHasher {

  @Override
  public String hacher(String motDePasse) {
    return "hache:" + motDePasse;
  }

  @Override
  public boolean correspond(String motDePasse, String motDePasseHash) {
    return motDePasse != null && ("hache:" + motDePasse).equals(motDePasseHash);
  }
}
