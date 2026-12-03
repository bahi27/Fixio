package fr.bahi27.app.security;

import fr.bahi27.domain.common.LimiteDebit;
import fr.bahi27.domain.common.LimiteurDebit;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

/** Repond 429 avec Retry-After quand un visiteur envoie trop de requetes a l'API. */
public class LimitationDebitFilter extends OncePerRequestFilter {

  private static final Logger log = LoggerFactory.getLogger(LimitationDebitFilter.class);

  private static final String PREFIXE_API = "/api/";

  private final LimiteurDebit limiteur;
  private final LimitesApi limites;
  private final ReponsesErreur erreurs;

  LimitationDebitFilter(LimiteurDebit limiteur, LimitesApi limites, ReponsesErreur erreurs) {
    this.limiteur = limiteur;
    this.limites = limites;
    this.erreurs = erreurs;
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest requete) {
    return !requete.getServletPath().startsWith(PREFIXE_API);
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest requete, HttpServletResponse reponse, FilterChain chaine)
      throws ServletException, IOException {
    LimiteDebit limite = limites.limite(requete);
    Optional<Duration> attente = limiteur.compter(limite, limites.visiteur(requete, limite));
    if (attente.isEmpty()) {
      chaine.doFilter(requete, reponse);
      return;
    }
    long secondes = attente.get().plusMillis(999).toSeconds();
    log.warn("Limite de debit '{}' atteinte", limite.nom());
    reponse.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(secondes));
    erreurs.ecrire(
        requete,
        reponse,
        HttpStatus.TOO_MANY_REQUESTS,
        "Trop de tentatives, veuillez reessayer dans " + secondes + " secondes");
  }
}
