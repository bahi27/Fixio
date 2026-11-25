package fr.bahi27.app.support;

import fr.bahi27.app.security.RoutesPubliques;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.context.ApplicationContext;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.RequestMappingInfoHandlerMapping;

/**
 * Inventaire des routes reellement enregistrees par l'application (controllers et actuator).
 *
 * <p>Outil de test : il permet de verifier le refus par defaut sans maintenir une liste a la main.
 * Le drapeau de documentation est lu dans la configuration active, comme en production.
 */
public final class InventaireRoutes {

  private InventaireRoutes() {}

  /** Couples (methode HTTP, chemin) des routes protegees, hors liste blanche. */
  public static List<Route> protegees(ApplicationContext contexte) {
    boolean documentationPublique = documentationPublique(contexte);
    List<Route> routes = new ArrayList<>();
    for (RequestMappingInfo info : mappings(contexte)) {
      for (String motif : info.getPatternValues()) {
        if (RoutesPubliques.estPublique(motif, documentationPublique)) {
          continue;
        }
        String chemin = concretiser(motif);
        if (chemin == null) {
          continue;
        }
        for (RequestMethod methode : methodes(info)) {
          routes.add(new Route(methode.name(), chemin));
        }
      }
    }
    return routes;
  }

  /** Chemins proteges, dedoublonnes. */
  public static List<String> cheminsProteges(ApplicationContext contexte) {
    List<String> chemins = new ArrayList<>();
    for (Route route : protegees(contexte)) {
      if (!chemins.contains(route.chemin())) {
        chemins.add(route.chemin());
      }
    }
    return chemins;
  }

  /** Meme valeur que celle utilisee pour construire la chaine de securite. */
  public static boolean documentationPublique(ApplicationContext contexte) {
    return contexte
        .getEnvironment()
        .getProperty("bahi27.securite.documentation-publique", Boolean.class, false);
  }

  private static List<RequestMappingInfo> mappings(ApplicationContext contexte) {
    List<RequestMappingInfo> infos = new ArrayList<>();
    contexte
        .getBeansOfType(RequestMappingInfoHandlerMapping.class)
        .values()
        .forEach(mapping -> infos.addAll(mapping.getHandlerMethods().keySet()));
    return infos;
  }

  private static Set<RequestMethod> methodes(RequestMappingInfo info) {
    Set<RequestMethod> methodes = info.getMethodsCondition().getMethods();
    return methodes.isEmpty() ? Set.of(RequestMethod.GET) : methodes;
  }

  /** Remplace les variables de chemin par une valeur neutre ; ignore les motifs non concrets. */
  private static String concretiser(String motif) {
    if (motif.isEmpty() || motif.contains("*")) {
      return null;
    }
    return motif.replaceAll("\\{[^}]*}", "1");
  }

  /** Une route appelable : methode HTTP et chemin concret. */
  public record Route(String methode, String chemin) {}
}
