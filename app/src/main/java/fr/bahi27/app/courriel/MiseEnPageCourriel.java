package fr.bahi27.app.courriel;

import org.springframework.web.util.HtmlUtils;

/**
 * Version HTML d'un courriel : le nom du site en texte, puis le message. Aucune image ni feuille de
 * style distante, que les messageries bloquent et qui trahissent l'ouverture du message.
 */
final class MiseEnPageCourriel {

  /**
   * Memes valeurs que --couleur-marque et --couleur-marque-survol (front/src/styles/tokens.css).
   */
  private static final String COULEUR_MARQUE = "#C2410C";

  private static final String COULEUR_LIEN = "#9A3412";

  private static final String PAGE =
      """
      <!doctype html>
      <html lang="fr">
      <body style="margin:0;background:#F7F5F2;color:#1F2430;font:16px/1.5 sans-serif">
      <div style="padding:16px 24px;background:#FFFFFF;border-bottom:1px solid #E4DED6;font-size:22px;font-weight:800">%s</div>
      <div style="padding:24px;background:#FFFFFF">%s</div>
      </body>
      </html>
      """;

  private MiseEnPageCourriel() {}

  static String html(String nomApplication, String corps) {
    return PAGE.formatted(nomEnCouleur(nomApplication), paragraphes(corps));
  }

  /** Comme le logo du site : le dernier mot du nom (« Pro ») prend la couleur de la marque. */
  private static String nomEnCouleur(String nom) {
    int dernierMot = nom.lastIndexOf(' ') + 1;
    return echapper(nom.substring(0, dernierMot))
        + "<span style=\"color:%s\">%s</span>"
            .formatted(COULEUR_MARQUE, echapper(nom.substring(dernierMot)));
  }

  /**
   * Le texte est echappe d'abord : seuls les liens et les retours a la ligne deviennent du HTML.
   */
  private static String paragraphes(String corps) {
    return echapper(corps.strip())
        .replaceAll(
            "https?://[^\\s<]+", "<a href=\"$0\" style=\"color:" + COULEUR_LIEN + "\">$0</a>")
        .replace("\n", "<br>\n");
  }

  private static String echapper(String texte) {
    return HtmlUtils.htmlEscape(texte, "UTF-8");
  }
}
