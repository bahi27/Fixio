package fr.bahi27.domain.common;

import java.util.function.Supplier;

/**
 * Port vers le gestionnaire de transactions : tout ce qui est execute dans {@code executer} est
 * enregistre en entier ou pas du tout. Appele a l'interieur d'une transaction deja ouverte, il la
 * rejoint au lieu d'en ouvrir une nouvelle.
 */
public interface Transaction {

  <T> T executer(Supplier<T> casUsage);
}
