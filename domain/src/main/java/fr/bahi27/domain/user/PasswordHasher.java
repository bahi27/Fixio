package fr.bahi27.domain.user;

/** Port de hachage des mots de passe : l'implementation vit hors du domaine. */
public interface PasswordHasher {

  String hacher(String motDePasse);

  boolean correspond(String motDePasse, String motDePasseHash);
}
