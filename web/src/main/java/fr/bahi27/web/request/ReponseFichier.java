package fr.bahi27.web.request;

import fr.bahi27.application.request.FichierTelecharge;
import java.nio.charset.StandardCharsets;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/**
 * Reponse de telechargement : toujours en piece jointe, avec le type verifie a l'envoi et nosniff,
 * pour que le navigateur n'interprete jamais le contenu.
 */
final class ReponseFichier {

  private ReponseFichier() {}

  static ResponseEntity<InputStreamResource> depuis(FichierTelecharge fichier) {
    ContentDisposition disposition =
        ContentDisposition.attachment()
            .filename(fichier.nomFichier(), StandardCharsets.UTF_8)
            .build();
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(fichier.typeMime()))
        .contentLength(fichier.tailleOctets())
        .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
        .header("X-Content-Type-Options", "nosniff")
        .body(new InputStreamResource(fichier.contenu()));
  }
}
