package fr.bahi27.web.user;

import fr.bahi27.application.user.AdresseService;
import fr.bahi27.domain.user.Role;
import fr.bahi27.web.common.RolesAutorises;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Adresses de l'utilisateur connecte : uniquement les siennes. */
@RestController
@RequestMapping("/api/utilisateurs/moi/adresses")
@RolesAutorises({Role.CLIENT, Role.ARTISAN})
public class AdresseController {

  private final AdresseService adresseService;

  public AdresseController(AdresseService adresseService) {
    this.adresseService = adresseService;
  }

  @GetMapping
  public List<AdresseReponse> lister(HttpServletRequest requete) {
    return adresseService.lister(utilisateurId(requete)).stream()
        .map(AdresseReponse::depuis)
        .toList();
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public AdresseReponse ajouter(
      HttpServletRequest requete, @Valid @RequestBody AdresseRequete corps) {
    return AdresseReponse.depuis(
        adresseService.ajouter(utilisateurId(requete), corps.versCommande()));
  }

  @PutMapping("/{adresseId}/defaut")
  public AdresseReponse definirParDefaut(HttpServletRequest requete, @PathVariable Long adresseId) {
    return AdresseReponse.depuis(
        adresseService.definirParDefaut(utilisateurId(requete), adresseId));
  }

  @DeleteMapping("/{adresseId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void supprimer(HttpServletRequest requete, @PathVariable Long adresseId) {
    adresseService.supprimer(utilisateurId(requete), adresseId);
  }

  private Long utilisateurId(HttpServletRequest requete) {
    return UtilisateurCourant.depuis(requete).getId();
  }
}
