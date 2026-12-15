package fr.bahi27.app.courriel;

import org.springframework.web.util.HtmlUtils;

/**
 * Version HTML d'un courriel : le nom du site en texte sur sa couleur, puis le message. Aucune
 * image ni feuille de style distante, que les messageries bloquent et qui trahissent l'ouverture du
 * message.
 */
final class MiseEnPageCourriel {

  /** Meme valeur que --couleur-principale du site (front/src/styles/tokens.css). */
  static final String COULEUR = "#C2410C";

  private static final String PAGE =
      """
      <!doctype html>
      <html lang="fr">
      <body style="margin:0;background:#F7F5F2;color:#1F2430;font:16px/1.5 sans-serif">
      <div style="padding:16px 24px;background:%s;color:#FFFFFF;font-size:22px;font-weight:800">%s</div>
      <div style="padding:24px;background:#FFFFFF">%s</div>
      </body>
      </html>
      """;

  private MiseEnPageCourriel() {}

  static String html(String nomApplication, String corps) {
    return PAGE.formatted(COULEUR, echapper(nomApplication), paragraphes(corps));
  }

  /**
   * Le texte est echappe d'abord : seuls les liens et les retours a la ligne deviennent du HTML.
   */
  private static String paragraphes(String corps) {
    return echapper(corps.strip())
        .replaceAll("https?://[^\\s<]+", "<a href=\"$0\" style=\"color:" + COULEUR + "\">$0</a>")
        .replace("\n", "<br>\n");
  }

  private static String echapper(String texte) {
    return HtmlUtils.htmlEscape(texte, "UTF-8");
  }
}
