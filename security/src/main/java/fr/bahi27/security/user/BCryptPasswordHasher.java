package fr.bahi27.security.user;

import fr.bahi27.domain.user.PasswordHasher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/** Hachage BCrypt : lent volontairement, avec un sel different par mot de passe. */
public class BCryptPasswordHasher implements PasswordHasher {

  private static final int COUT = 12;

  private final BCryptPasswordEncoder encodeur = new BCryptPasswordEncoder(COUT);

  @Override
  public String hacher(String motDePasse) {
    return encodeur.encode(motDePasse);
  }

  @Override
  public boolean correspond(String motDePasse, String motDePasseHash) {
    return encodeur.matches(motDePasse, motDePasseHash);
  }
}
