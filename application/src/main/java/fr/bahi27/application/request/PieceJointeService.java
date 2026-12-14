package fr.bahi27.application.request;

import fr.bahi27.domain.common.Antivirus;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.FileStorage;
import fr.bahi27.domain.request.FormatImage;
import fr.bahi27.domain.request.PieceJointe;
import fr.bahi27.domain.request.PieceJointeRepository;
import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

/** Photos jointes a une demande : seul le client les change, les artisans autorises les voient. */
public class PieceJointeService {

  private final DemandeService demandeService;
  private final DemandeArtisanService demandeArtisanService;
  private final PieceJointeRepository pieceJointeRepository;
  private final FileStorage fileStorage;
  private final Transaction transaction;
  private final Antivirus antivirus;

  public PieceJointeService(
      DemandeService demandeService,
      DemandeArtisanService demandeArtisanService,
      PieceJointeRepository pieceJointeRepository,
      FileStorage fileStorage,
      Transaction transaction,
      Antivirus antivirus) {
    this.demandeService = demandeService;
    this.demandeArtisanService = demandeArtisanService;
    this.pieceJointeRepository = pieceJointeRepository;
    this.fileStorage = fileStorage;
    this.transaction = transaction;
    this.antivirus = antivirus;
  }

  /**
   * L'image est controlee, analysee par l'antivirus et nettoyee avant d'ouvrir la transaction : ce
   * travail est long et ne doit pas retenir une connexion a la base. Le fichier est ecrit en
   * dernier : s'il echoue, l'enregistrement est annule avec lui.
   */
  public PieceJointe ajouter(Long clientId, Long demandeId, String nomOrigine, byte[] contenu) {
    verifierPeutAjouter(clientId, demandeId);
    byte[] octets = contenu == null ? new byte[0] : contenu;
    PieceJointe.verifierTaille((long) octets.length);
    FormatImage format = FormatImage.detecter(debut(octets));
    antivirus.verifier(octets);
    byte[] propre = NettoyeurImage.nettoyer(octets, format);
    return transaction.executer(
        () -> {
          verifierPeutAjouter(clientId, demandeId);
          PieceJointe piece =
              pieceJointeRepository.sauvegarder(
                  new PieceJointe(demandeId, nomOrigine, format, propre.length, Instant.now()));
          fileStorage.sauvegarder(
              piece.getCleStockage(), new ByteArrayInputStream(propre), piece.getTypeMime());
          return piece;
        });
  }

  private void verifierPeutAjouter(Long clientId, Long demandeId) {
    demandeService
        .trouverSienne(clientId, demandeId)
        .verifierAjoutPieceJointe(pieceJointeRepository.trouverParDemande(demandeId).size());
  }

  /** Au plus cinq pieces par demande : la liste n'a pas besoin d'etre paginee. */
  public List<PieceJointe> lister(Long clientId, Long demandeId) {
    demandeService.trouverSienne(clientId, demandeId);
    return pieceJointeRepository.trouverParDemande(demandeId);
  }

  public FichierTelecharge telechargerPourClient(Long clientId, Long demandeId, Long pieceId) {
    demandeService.trouverSienne(clientId, demandeId);
    return fichier(trouverPiece(demandeId, pieceId));
  }

  /** Un artisan non autorise recoit la meme reponse que pour une piece qui n'existe pas. */
  public FichierTelecharge telechargerPourArtisan(
      Long artisanUtilisateurId, Long demandeId, Long pieceId) {
    try {
      demandeArtisanService.consulter(artisanUtilisateurId, demandeId);
    } catch (RessourceIntrouvableException demandeHorsDePortee) {
      throw introuvable();
    }
    return fichier(trouverPiece(demandeId, pieceId));
  }

  /** Metadonnees des pieces d'une demande que l'artisan a le droit de voir. */
  public List<PieceJointe> listerPourArtisan(Long artisanUtilisateurId, Long demandeId) {
    demandeArtisanService.consulter(artisanUtilisateurId, demandeId);
    return pieceJointeRepository.trouverParDemande(demandeId);
  }

  public void supprimer(Long clientId, Long demandeId, Long pieceId) {
    transaction.executer(
        () -> {
          Demande demande = demandeService.trouverSienne(clientId, demandeId);
          demande.verifierModificationPiecesJointes();
          PieceJointe piece = trouverPiece(demandeId, pieceId);
          pieceJointeRepository.supprimer(piece.getId());
          fileStorage.supprimer(piece.getCleStockage());
          return null;
        });
  }

  private PieceJointe trouverPiece(Long demandeId, Long pieceId) {
    return pieceJointeRepository
        .trouverParId(pieceId)
        .filter(piece -> piece.getDemandeId().equals(demandeId))
        .orElseThrow(this::introuvable);
  }

  private FichierTelecharge fichier(PieceJointe piece) {
    return new FichierTelecharge(
        piece.getNomFichier(),
        piece.getTypeMime(),
        piece.getTailleOctets(),
        fileStorage.lire(piece.getCleStockage()));
  }

  private RessourceIntrouvableException introuvable() {
    return new RessourceIntrouvableException("Piece jointe introuvable");
  }

  private static byte[] debut(byte[] contenu) {
    return Arrays.copyOf(contenu, Math.min(contenu.length, FormatImage.OCTETS_NECESSAIRES));
  }
}
