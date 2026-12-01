package fr.bahi27.application.request;

import fr.bahi27.application.catalog.HabilitationArtisan;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.request.AccesArtisan;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.DemandeRepository;
import fr.bahi27.domain.request.FileStorage;
import fr.bahi27.domain.request.FormatImage;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.request.OffreRepository;
import fr.bahi27.domain.request.PieceJointe;
import fr.bahi27.domain.request.PieceJointeRepository;
import fr.bahi27.domain.request.StatutOffre;
import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

/** Photos jointes a une demande : seul le client les change, les artisans autorises les voient. */
public class PieceJointeService {

  private final DemandeService demandeService;
  private final DemandeRepository demandeRepository;
  private final OffreRepository offreRepository;
  private final PieceJointeRepository pieceJointeRepository;
  private final FileStorage fileStorage;
  private final ProfilArtisanService profilArtisanService;
  private final Transaction transaction;

  public PieceJointeService(
      DemandeService demandeService,
      DemandeRepository demandeRepository,
      OffreRepository offreRepository,
      PieceJointeRepository pieceJointeRepository,
      FileStorage fileStorage,
      ProfilArtisanService profilArtisanService,
      Transaction transaction) {
    this.demandeService = demandeService;
    this.demandeRepository = demandeRepository;
    this.offreRepository = offreRepository;
    this.pieceJointeRepository = pieceJointeRepository;
    this.fileStorage = fileStorage;
    this.profilArtisanService = profilArtisanService;
    this.transaction = transaction;
  }

  /** Le fichier est ecrit en dernier : s'il echoue, l'enregistrement est annule avec lui. */
  public PieceJointe ajouter(Long clientId, Long demandeId, String nomOrigine, byte[] contenu) {
    byte[] octets = contenu == null ? new byte[0] : contenu;
    return transaction.executer(
        () -> {
          Demande demande = demandeService.trouverSienne(clientId, demandeId);
          demande.verifierAjoutPieceJointe(
              pieceJointeRepository.trouverParDemande(demandeId).size());
          PieceJointe.verifierTaille((long) octets.length);
          FormatImage format = FormatImage.detecter(debut(octets));
          PieceJointe piece =
              pieceJointeRepository.sauvegarder(
                  new PieceJointe(demandeId, nomOrigine, format, octets.length, Instant.now()));
          fileStorage.sauvegarder(
              piece.getCleStockage(), new ByteArrayInputStream(octets), piece.getTypeMime());
          return piece;
        });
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
    Demande demande = demandeRepository.trouverParId(demandeId).orElseThrow(this::introuvable);
    if (!accesArtisan(artisanUtilisateurId, demandeId).peutConsulter(demande)) {
      throw introuvable();
    }
    return fichier(trouverPiece(demandeId, pieceId));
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

  private AccesArtisan accesArtisan(Long artisanUtilisateurId, Long demandeId) {
    HabilitationArtisan habilitation =
        profilArtisanService.consulterHabilitation(artisanUtilisateurId);
    return new AccesArtisan(
        habilitation.verifie(),
        habilitation.specialiteIds(),
        aEteRetenu(habilitation.profilId(), demandeId));
  }

  private boolean aEteRetenu(Long profilId, Long demandeId) {
    if (profilId == null) {
      return false;
    }
    for (Offre offre : offreRepository.trouverParDemande(demandeId)) {
      if (offre.getStatut() == StatutOffre.ACCEPTEE && offre.getArtisanId().equals(profilId)) {
        return true;
      }
    }
    return false;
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
