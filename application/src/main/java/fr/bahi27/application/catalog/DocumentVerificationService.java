package fr.bahi27.application.catalog;

import fr.bahi27.application.request.NettoyeurImage;
import fr.bahi27.domain.catalog.DocumentVerification;
import fr.bahi27.domain.catalog.DocumentVerificationRepository;
import fr.bahi27.domain.catalog.FormatDocument;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.Antivirus;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.request.FileStorage;
import fr.bahi27.domain.request.FormatImage;
import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

/**
 * Documents de verification : l'artisan les envoie et peut les retirer, seul l'administrateur les
 * lit. Ils sont ranges dans un stockage prive, distinct des photos, et chaque acces est journalise.
 */
public class DocumentVerificationService {

  /** Documents supprimes par passage de la tache de purge. */
  static final int LOT_PURGE = 100;

  private final ProfilArtisanRepository profilRepository;
  private final DocumentVerificationRepository documentRepository;
  private final FileStorage stockagePrive;
  private final Audit audit;
  private final Transaction transaction;
  private final Antivirus antivirus;

  public DocumentVerificationService(
      ProfilArtisanRepository profilRepository,
      DocumentVerificationRepository documentRepository,
      FileStorage stockagePrive,
      Audit audit,
      Transaction transaction,
      Antivirus antivirus) {
    this.profilRepository = profilRepository;
    this.documentRepository = documentRepository;
    this.stockagePrive = stockagePrive;
    this.audit = audit;
    this.transaction = transaction;
    this.antivirus = antivirus;
  }

  /** Document de verification : pendant l'attente de la decision, trois au plus. */
  public DocumentVerification envoyer(Acteur artisan, String nomOrigine, byte[] contenu) {
    verifierEnvoiPossible(artisan);
    Fichier fichier = controler(nomOrigine, contenu);
    return transaction.executer(
        () -> enregistrer(artisan, verifierEnvoiPossible(artisan), fichier, false));
  }

  /**
   * Attestation d'assurance : a tout moment. L'ancienne est effacee en dernier : si l'envoi echoue,
   * elle reste.
   */
  public DocumentVerification envoyerAssurance(Acteur artisan, String nomOrigine, byte[] contenu) {
    Long profilId = profilDe(artisan.utilisateurId()).getId();
    Fichier fichier = controler(nomOrigine, contenu);
    return transaction.executer(
        () -> {
          List<DocumentVerification> anciennes =
              documentRepository.trouverParProfil(profilId).stream()
                  .filter(DocumentVerification::estAssurance)
                  .toList();
          DocumentVerification nouvelle = enregistrer(artisan, profilId, fichier, true);
          anciennes.forEach(ancienne -> effacer(artisan, ActionAudit.DOCUMENT_SUPPRIME, ancienne));
          return nouvelle;
        });
  }

  private Long verifierEnvoiPossible(Acteur artisan) {
    ProfilArtisan profil = profilDe(artisan.utilisateurId());
    DocumentVerification.verifierEnvoi(profil.getStatutVerification(), enCours(profil.getId()));
    return profil.getId();
  }

  private record Fichier(String nomOrigine, FormatDocument format, byte[] contenu) {}

  /**
   * Le contenu est controle et analyse par l'antivirus, et une image est reconstruite sans ses
   * metadonnees, avant d'ouvrir la transaction.
   */
  private Fichier controler(String nomOrigine, byte[] contenu) {
    byte[] octets = contenu == null ? new byte[0] : contenu;
    DocumentVerification.verifierTaille(octets.length);
    FormatDocument format = FormatDocument.detecter(debut(octets));
    antivirus.verifier(octets);
    byte[] propre = nettoyer(octets, format);
    DocumentVerification.verifierTaille(propre.length);
    return new Fichier(nomOrigine, format, propre);
  }

  /** Le fichier est ecrit en dernier : s'il echoue, l'enregistrement est annule. */
  private DocumentVerification enregistrer(
      Acteur artisan, Long profilId, Fichier fichier, boolean assurance) {
    byte[] contenu = fichier.contenu();
    DocumentVerification document =
        documentRepository.sauvegarder(
            new DocumentVerification(
                profilId,
                fichier.nomOrigine(),
                fichier.format(),
                contenu.length,
                assurance,
                Instant.now()));
    stockagePrive.sauvegarder(
        document.getCleStockage(), new ByteArrayInputStream(contenu), document.getTypeMime());
    journaliser(artisan, ActionAudit.DOCUMENT_ENVOYE, document, document.getEnvoyeLe());
    return document;
  }

  /** Documents de l'artisan connecte, avec leur date de suppression une fois la decision prise. */
  public List<DocumentVerification> lister(Long utilisateurId) {
    return documentRepository.trouverParProfil(profilDe(utilisateurId).getId());
  }

  /** L'artisan peut retirer un document a tout moment : rien ne l'oblige a le laisser. */
  public void supprimer(Acteur artisan, Long documentId) {
    transaction.executer(
        () -> {
          ProfilArtisan profil = profilDe(artisan.utilisateurId());
          DocumentVerification document = documentDe(profil.getId(), documentId);
          effacer(artisan, ActionAudit.DOCUMENT_SUPPRIME, document);
          return null;
        });
  }

  /** ADMIN : documents d'un profil a verifier. */
  public List<DocumentVerification> listerPourAdministrateur(Long profilId) {
    profilRepository.trouverParId(profilId).orElseThrow(this::profilIntrouvable);
    return documentRepository.trouverParProfil(profilId);
  }

  /** ADMIN : chaque lecture d'un document est journalisee. */
  public DocumentTelecharge telecharger(Acteur administrateur, Long profilId, Long documentId) {
    DocumentVerification document =
        transaction.executer(
            () -> {
              DocumentVerification lu = documentDe(profilId, documentId);
              journaliser(administrateur, ActionAudit.DOCUMENT_CONSULTE, lu, Instant.now());
              return lu;
            });
    return new DocumentTelecharge(
        document.getNomFichier(),
        document.getTypeMime(),
        document.getTailleOctets(),
        stockagePrive.lire(document.getCleStockage()));
  }

  /** Supprime les documents dont la date est passee ; rend le nombre de documents supprimes. */
  public int purgerLesDocumentsEchus() {
    List<DocumentVerification> echus =
        documentRepository.trouverASupprimer(Instant.now(), LOT_PURGE);
    for (DocumentVerification document : echus) {
      transaction.executer(
          () -> {
            effacer(Acteur.systeme(), ActionAudit.DOCUMENT_PURGE, document);
            return null;
          });
    }
    return echus.size();
  }

  /** La ligne d'abord, le fichier en dernier : s'il resiste, la transaction est annulee. */
  private void effacer(Acteur acteur, ActionAudit action, DocumentVerification document) {
    documentRepository.supprimer(document.getId());
    journaliser(acteur, action, document, Instant.now());
    stockagePrive.supprimer(document.getCleStockage());
  }

  private void journaliser(
      Acteur acteur, ActionAudit action, DocumentVerification document, Instant maintenant) {
    audit.enregistrer(
        EvenementAudit.nouveau(
            acteur,
            action,
            document.getId(),
            "profil " + document.getProfilArtisanId(),
            maintenant));
  }

  private long enCours(Long profilId) {
    return documentRepository.trouverParProfil(profilId).stream()
        .filter(DocumentVerification::estEnCours)
        .count();
  }

  private ProfilArtisan profilDe(Long utilisateurId) {
    return profilRepository
        .trouverParUtilisateur(utilisateurId)
        .orElseThrow(this::profilIntrouvable);
  }

  /** Document absent ou d'un autre profil : meme reponse, son existence n'est pas revelee. */
  private DocumentVerification documentDe(Long profilId, Long documentId) {
    return documentRepository
        .trouverParId(documentId)
        .filter(document -> document.getProfilArtisanId().equals(profilId))
        .orElseThrow(() -> new RessourceIntrouvableException("Document introuvable"));
  }

  private RessourceIntrouvableException profilIntrouvable() {
    return new RessourceIntrouvableException("Profil artisan introuvable");
  }

  private static byte[] nettoyer(byte[] octets, FormatDocument format) {
    if (format == FormatDocument.JPEG) {
      return NettoyeurImage.nettoyer(octets, FormatImage.JPEG);
    }
    if (format == FormatDocument.PNG) {
      return NettoyeurImage.nettoyer(octets, FormatImage.PNG);
    }
    return octets;
  }

  private static byte[] debut(byte[] contenu) {
    return Arrays.copyOf(contenu, Math.min(contenu.length, FormatDocument.OCTETS_NECESSAIRES));
  }
}
