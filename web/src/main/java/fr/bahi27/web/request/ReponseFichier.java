package fr.bahi27.web.request;

import fr.bahi27.application.request.FichierTelecharge;
import fr.bahi27.web.common.Telechargement;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;

/**
 * Reponse de telechargement : toujours en piece jointe, avec le type verifie a l'envoi et nosniff,
 * pour que le navigateur n'interprete jamais le contenu.
 */
final class ReponseFichier {

  private ReponseFichier() {}

  static ResponseEntity<InputStreamResource> depuis(FichierTelecharge fichier) {
    return Telechargement.enPieceJointe(
        fichier.nomFichier(), fichier.typeMime(), fichier.tailleOctets(), fichier.contenu());
  }
}
