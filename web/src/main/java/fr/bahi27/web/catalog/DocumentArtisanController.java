package fr.bahi27.web.catalog;

import fr.bahi27.application.catalog.DocumentVerificationService;
import fr.bahi27.application.catalog.VerificationArtisanService;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.web.common.ActeurCourant;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Dossier de verification de l'artisan connecte : documents prives et demande de nouvel examen.
 * L'artisan ne relit jamais le contenu d'un document : il voit son nom, son type et sa taille.
 */
@RestController
@RequestMapping("/api/artisans/moi/profil")
public class DocumentArtisanController {

  private final DocumentVerificationService documentService;
  private final VerificationArtisanService verificationService;

  public DocumentArtisanController(
      DocumentVerificationService documentService, VerificationArtisanService verificationService) {
    this.documentService = documentService;
    this.verificationService = verificationService;
  }

  /** L'attestation d'assurance s'envoie a tout moment ; les autres, avant la decision. */
  @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public DocumentReponse envoyer(
      HttpServletRequest requete,
      @RequestParam("fichier") MultipartFile fichier,
      @RequestParam(defaultValue = "false") boolean assurance) {
    Acteur artisan = ActeurCourant.depuis(requete);
    String nom = fichier.getOriginalFilename();
    return DocumentReponse.depuis(
        assurance
            ? documentService.envoyerAssurance(artisan, nom, octets(fichier))
            : documentService.envoyer(artisan, nom, octets(fichier)));
  }

  @GetMapping("/documents")
  public List<DocumentReponse> lister(HttpServletRequest requete) {
    return documentService.lister(UtilisateurCourant.depuis(requete).getId()).stream()
        .map(DocumentReponse::depuis)
        .toList();
  }

  @DeleteMapping("/documents/{documentId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void supprimer(HttpServletRequest requete, @PathVariable Long documentId) {
    documentService.supprimer(ActeurCourant.depuis(requete), documentId);
  }

  /** Apres un refus : le profil repasse EN_ATTENTE et le motif disparait. */
  @PostMapping("/reexamen")
  public ProfilArtisanReponse demanderReexamen(HttpServletRequest requete) {
    return ProfilArtisanReponse.depuis(
        verificationService.demanderReexamen(UtilisateurCourant.depuis(requete).getId()));
  }

  private static byte[] octets(MultipartFile fichier) {
    try {
      return fichier.getBytes();
    } catch (IOException erreur) {
      throw new UncheckedIOException("Lecture du fichier envoye impossible", erreur);
    }
  }
}
