package fr.bahi27.domain.request;

import fr.bahi27.domain.common.RegleMetierException;

/**
 * Lieu d'intervention copie depuis l'adresse du client a la creation de la demande. Seuls la ville
 * et le code postal sont gardes : l'adresse complete reste dans le module user.
 */
public record LieuDemande(Long adresseId, String codePostal, String ville) {

  public static final int LONGUEUR_MAX_CODE_POSTAL = 10;
  public static final int LONGUEUR_MAX_VILLE = 100;

  public LieuDemande {
    if (adresseId == null) {
      throw new RegleMetierException("L'adresse d'intervention est obligatoire");
    }
    codePostal = exigerTexte(codePostal, LONGUEUR_MAX_CODE_POSTAL, "Le code postal");
    ville = exigerTexte(ville, LONGUEUR_MAX_VILLE, "La ville");
  }

  private static String exigerTexte(String texte, int longueurMax, String nomChamp) {
    if (texte == null || texte.isBlank()) {
      throw new RegleMetierException(nomChamp + " est obligatoire");
    }
    String texteNettoye = texte.trim();
    if (texteNettoye.length() > longueurMax) {
      throw new RegleMetierException(
          nomChamp + " ne peut pas depasser " + longueurMax + " caracteres");
    }
    return texteNettoye;
  }
}
