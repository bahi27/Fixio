package fr.bahi27.web.user;

import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.user.AdministrationUtilisateurService;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.user.FiltreUtilisateurs;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.web.common.ActeurCourant;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.PaginationRequete;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Comptes utilisateurs : role ADMIN exige par la chaine de securite. */
@RestController
@RequestMapping("/api/admin/utilisateurs")
public class AdminUtilisateurController {

  private final AdministrationUtilisateurService service;
  private final ProfilArtisanService profilArtisanService;

  public AdminUtilisateurController(
      AdministrationUtilisateurService service, ProfilArtisanService profilArtisanService) {
    this.service = service;
    this.profilArtisanService = profilArtisanService;
  }

  /** L'email se cherche en entier (insensible a la casse). */
  @GetMapping
  public PageReponse<UtilisateurAdminReponse> lister(
      @RequestParam(required = false) Role role,
      @RequestParam(required = false) StatutUtilisateur statut,
      @RequestParam(required = false) String email,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    return PageReponse.depuis(
        service.lister(new FiltreUtilisateurs(role, statut, email), pageRequete),
        pageRequete,
        UtilisateurAdminReponse::depuis);
  }

  @GetMapping("/{utilisateurId}")
  public CompteFicheAdminReponse consulter(
      HttpServletRequest requete, @PathVariable Long utilisateurId) {
    return fiche(service.consulter(ActeurCourant.depuis(requete), utilisateurId));
  }

  @PostMapping("/{utilisateurId}/suspension")
  public CompteFicheAdminReponse suspendre(
      HttpServletRequest requete,
      @PathVariable Long utilisateurId,
      @Valid @RequestBody(required = false) SuspensionRequete corps) {
    String motif = corps == null ? null : corps.motif();
    return fiche(service.suspendre(ActeurCourant.depuis(requete), utilisateurId, motif));
  }

  @PostMapping("/{utilisateurId}/reactivation")
  public CompteFicheAdminReponse reactiver(
      HttpServletRequest requete, @PathVariable Long utilisateurId) {
    return fiche(service.reactiver(ActeurCourant.depuis(requete), utilisateurId));
  }

  private CompteFicheAdminReponse fiche(Utilisateur utilisateur) {
    return CompteFicheAdminReponse.depuis(
        utilisateur, profilArtisanService.metiersDuCompte(utilisateur.getId()));
  }
}
