package fr.bahi27.application.catalog;

import fr.bahi27.domain.catalog.DocumentVerification;
import fr.bahi27.domain.catalog.DocumentVerificationRepository;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.catalog.StatutVerification;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.RegleMetierException;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import java.time.Duration;
import java.time.Instant;

/**
 * Decision de l'administrateur sur un profil artisan : statut, motif d'un refus, suppression
 * planifiee des documents et ligne du journal, dans une seule transaction.
 */
public class VerificationArtisanService {

  private final ProfilArtisanRepository profilRepository;
  private final DocumentVerificationRepository documentRepository;
  private final Audit audit;
  private final Transaction transaction;
  private final Duration conservationDocuments;

  public VerificationArtisanService(
      ProfilArtisanRepository profilRepository,
      DocumentVerificationRepository documentRepository,
      Audit audit,
      Transaction transaction,
      Duration conservationDocuments) {
    this.profilRepository = profilRepository;
    this.documentRepository = documentRepository;
    this.audit = audit;
    this.transaction = transaction;
    this.conservationDocuments = conservationDocuments;
  }

  /** Seul un profil en attente devient VERIFIE ou REFUSE ; un refus exige un motif. */
  public ProfilArtisan decider(
      Acteur administrateur, Long profilId, StatutVerification cible, String motif) {
    if (cible == null || cible == StatutVerification.EN_ATTENTE) {
      throw new RegleMetierException("Le statut cible doit etre VERIFIE ou REFUSE");
    }
    return transaction.executer(
        () -> {
          ProfilArtisan profil =
              profilRepository
                  .trouverParId(profilId)
                  .orElseThrow(
                      () -> new RessourceIntrouvableException("Profil artisan introuvable"));
          Instant maintenant = Instant.now();
          appliquer(profil, cible, motif, maintenant);
          ProfilArtisan enregistre = profilRepository.sauvegarder(profil);
          planifierSuppressionDesDocuments(profilId, maintenant.plus(conservationDocuments));
          journaliser(administrateur, enregistre, maintenant);
          return enregistre;
        });
  }

  /** L'artisan refuse corrige son dossier, puis demande un nouvel examen. */
  public ProfilArtisan demanderReexamen(Long utilisateurId) {
    return transaction.executer(
        () -> {
          ProfilArtisan profil =
              profilRepository
                  .trouverParUtilisateur(utilisateurId)
                  .orElseThrow(
                      () -> new RessourceIntrouvableException("Profil artisan introuvable"));
          profil.demanderReexamen(Instant.now());
          return profilRepository.sauvegarder(profil);
        });
  }

  private static void appliquer(
      ProfilArtisan profil, StatutVerification cible, String motif, Instant maintenant) {
    if (cible == StatutVerification.VERIFIE) {
      profil.verifier(maintenant);
    } else {
      profil.refuser(motif, maintenant);
    }
  }

  private void planifierSuppressionDesDocuments(Long profilId, Instant date) {
    for (DocumentVerification document : documentRepository.trouverParProfil(profilId)) {
      document.planifierSuppression(date);
      documentRepository.sauvegarder(document);
    }
  }

  private void journaliser(Acteur administrateur, ProfilArtisan profil, Instant maintenant) {
    boolean verifie = profil.getStatutVerification() == StatutVerification.VERIFIE;
    audit.enregistrer(
        EvenementAudit.avecMotif(
            administrateur,
            verifie ? ActionAudit.ARTISAN_VERIFIE : ActionAudit.ARTISAN_REFUSE,
            profil.getId(),
            profil.getSuivi().motifRefus(),
            maintenant));
  }
}
