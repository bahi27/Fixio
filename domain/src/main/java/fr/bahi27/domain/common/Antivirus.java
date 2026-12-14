package fr.bahi27.domain.common;

/** Analyse antivirus d'un fichier envoye, avant tout stockage. */
public interface Antivirus {

  /** Message du refus : le nom du virus n'est jamais renvoye au client. */
  String REFUSE = "Le fichier a ete refuse par l'analyse antivirus";

  /**
   * Ne rend rien si le fichier est sain. Lance RegleMetierException (400) s'il est infecte, et
   * AntivirusIndisponibleException (503) si l'analyse est impossible : dans le doute, on refuse.
   */
  void verifier(byte[] contenu);
}
