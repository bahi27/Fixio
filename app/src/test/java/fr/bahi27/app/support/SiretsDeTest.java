package fr.bahi27.app.support;

import java.util.concurrent.atomic.AtomicInteger;

/** SIRET valides et distincts pour les tests d'integration qui partagent une meme base. */
public final class SiretsDeTest {

  private static final AtomicInteger COMPTEUR = new AtomicInteger(1);

  private SiretsDeTest() {}

  /** Retourne un SIRET de 14 chiffres dont la cle de Luhn est valide. */
  public static String unique() {
    String base = "3%012d".formatted(COMPTEUR.getAndIncrement());
    int somme = 0;
    for (int position = 0; position < 13; position++) {
      int chiffre = base.charAt(position) - '0';
      if (position % 2 == 0) {
        chiffre = chiffre * 2;
        if (chiffre > 9) {
          chiffre = chiffre - 9;
        }
      }
      somme = somme + chiffre;
    }
    int cle = (10 - somme % 10) % 10;
    return base + cle;
  }
}
