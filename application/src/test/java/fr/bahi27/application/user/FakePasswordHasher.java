package fr.bahi27.application.user;

import fr.bahi27.domain.user.PasswordHasher;

/** Hachage factice et reversible : suffisant pour verifier l'orchestration. */
public class FakePasswordHasher implements PasswordHasher {

  @Override
  public String hacher(String motDePasse) {
    return "hache:" + motDePasse;
  }

  @Override
  public boolean correspond(String motDePasse, String motDePasseHash) {
    return motDePasse != null
        && motDePasseHash != null
        && motDePasseHash.equals(hacher(motDePasse));
  }
}
