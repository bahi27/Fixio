package fr.bahi27.application.user;

import fr.bahi27.application.request.FichierTelecharge;
import fr.bahi27.application.request.NettoyeurImage;
import fr.bahi27.domain.common.Antivirus;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.request.FileStorage;
import fr.bahi27.domain.request.FormatImage;
import fr.bahi27.domain.request.PieceJointe;
import fr.bahi27.domain.user.PhotoProfil;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.io.ByteArrayInputStream;
import java.util.Optional;

/**
 * Photo de profil du titulaire. Les autres la voient par PhotosArtisansService et
 * PhotosMissionService.
 */
public class PhotoProfilService {

  /** Le plus grand cote affiche est de 96 px : assez pour un ecran tres dense, rien de plus. */
  static final int COTE_MAX = 512;

  private final UtilisateurRepository utilisateurRepository;
  private final FileStorage stockage;
  private final Antivirus antivirus;
  private final Transaction transaction;

  public PhotoProfilService(
      UtilisateurRepository utilisateurRepository,
      FileStorage stockage,
      Antivirus antivirus,
      Transaction transaction) {
    this.utilisateurRepository = utilisateurRepository;
    this.stockage = stockage;
    this.antivirus = antivirus;
    this.transaction = transaction;
  }

  /**
   * Le controle et le nettoyage, longs, se font avant la transaction. L'ancien fichier est efface
   * apres : un echec laisse un orphelin, jamais un compte dont la photo a disparu.
   */
  public Utilisateur enregistrer(Long utilisateurId, byte[] contenu) {
    byte[] octets = contenu == null ? new byte[0] : contenu;
    PieceJointe.verifierTaille((long) octets.length);
    FormatImage format = FormatImage.detecter(octets);
    antivirus.verifier(octets);
    byte[] propre = NettoyeurImage.reduire(octets, format, COTE_MAX);
    PhotoProfil photo = PhotoProfil.nouvelle(format.getTypeMime(), propre.length);
    return remplacer(utilisateurId, photo, propre);
  }

  public void supprimer(Long utilisateurId) {
    remplacer(utilisateurId, null, null);
  }

  /** Sans photo : meme reponse 404 que pour une ressource qu'on n'a pas le droit de voir. */
  public FichierTelecharge lire(Long utilisateurId) {
    PhotoProfil photo =
        utilisateurRepository
            .trouverParId(utilisateurId)
            .flatMap(Utilisateur::getPhoto)
            .orElseThrow(PhotoProfilService::introuvable);
    return new FichierTelecharge(
        "photo", photo.typeMime(), photo.tailleOctets(), stockage.lire(photo.cleStockage()));
  }

  public static RessourceIntrouvableException introuvable() {
    return new RessourceIntrouvableException("Photo introuvable");
  }

  private Utilisateur remplacer(Long utilisateurId, PhotoProfil photo, byte[] contenu) {
    Changement changement =
        transaction.executer(
            () -> {
              Utilisateur utilisateur =
                  utilisateurRepository
                      .trouverParId(utilisateurId)
                      .orElseThrow(PhotoProfilService::introuvable);
              Optional<PhotoProfil> ancienne = utilisateur.getPhoto();
              utilisateur.changerPhoto(photo);
              Utilisateur enregistre = utilisateurRepository.sauvegarder(utilisateur);
              ecrire(photo, contenu);
              return new Changement(enregistre, ancienne);
            });
    changement.ancienne().map(PhotoProfil::cleStockage).ifPresent(stockage::supprimer);
    return changement.utilisateur();
  }

  private void ecrire(PhotoProfil photo, byte[] contenu) {
    if (photo != null) {
      stockage.sauvegarder(
          photo.cleStockage(), new ByteArrayInputStream(contenu), photo.typeMime());
    }
  }

  private record Changement(Utilisateur utilisateur, Optional<PhotoProfil> ancienne) {}
}
