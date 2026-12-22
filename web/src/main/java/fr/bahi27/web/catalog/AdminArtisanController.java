package fr.bahi27.web.catalog;

import fr.bahi27.application.catalog.DocumentTelecharge;
import fr.bahi27.application.catalog.DocumentVerificationService;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.catalog.VerificationArtisanService;
import fr.bahi27.domain.catalog.StatutVerification;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.web.common.ActeurCourant;
import fr.bahi27.web.common.PageReponse;
import fr.bahi27.web.common.PaginationRequete;
import fr.bahi27.web.common.Telechargement;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Verification des artisans : role ADMIN exige par la chaine de securite. */
@RestController
@RequestMapping("/api/admin/artisans")
public class AdminArtisanController {

  private final ProfilArtisanService profilArtisanService;
  private final VerificationArtisanService verificationService;
  private final DocumentVerificationService documentService;

  public AdminArtisanController(
      ProfilArtisanService profilArtisanService,
      VerificationArtisanService verificationService,
      DocumentVerificationService documentService) {
    this.profilArtisanService = profilArtisanService;
    this.verificationService = verificationService;
    this.documentService = documentService;
  }

  @GetMapping
  public PageReponse<ArtisanAVerifierReponse> lister(
      @RequestParam(defaultValue = "EN_ATTENTE") StatutVerification statut,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int taille) {
    PageRequete pageRequete = PaginationRequete.versPageRequete(page, taille);
    return PageReponse.depuis(
        profilArtisanService.listerParStatut(statut, pageRequete),
        pageRequete,
        ArtisanAVerifierReponse::depuis);
  }

  @GetMapping("/{profilId}")
  public ArtisanAVerifierReponse consulter(@PathVariable Long profilId) {
    return ArtisanAVerifierReponse.depuis(profilArtisanService.consulterParId(profilId));
  }

  @PutMapping("/{profilId}/verification")
  public ProfilArtisanReponse verifier(
      HttpServletRequest requete,
      @PathVariable Long profilId,
      @Valid @RequestBody VerificationArtisanRequete corps) {
    return ProfilArtisanReponse.depuis(
        verificationService.decider(
            ActeurCourant.depuis(requete), profilId, corps.statut(), corps.motif()));
  }

  @GetMapping("/{profilId}/documents")
  public List<DocumentReponse> documents(@PathVariable Long profilId) {
    return documentService.listerPourAdministrateur(profilId).stream()
        .map(DocumentReponse::depuis)
        .toList();
  }

  /** Lecture journalisee ; jamais mise en cache, toujours en piece jointe. */
  @GetMapping("/{profilId}/documents/{documentId}/contenu")
  public ResponseEntity<InputStreamResource> telecharger(
      HttpServletRequest requete, @PathVariable Long profilId, @PathVariable Long documentId) {
    DocumentTelecharge document =
        documentService.telecharger(ActeurCourant.depuis(requete), profilId, documentId);
    return Telechargement.prive(
        document.nomFichier(), document.typeMime(), document.tailleOctets(), document.contenu());
  }
}
