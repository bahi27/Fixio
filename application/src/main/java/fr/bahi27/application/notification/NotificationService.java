package fr.bahi27.application.notification;

import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.common.Courriel;
import fr.bahi27.domain.common.MessageCourriel;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;

/**
 * Notifications par email, envoyees apres la transaction du cas d'usage. Seules les adresses
 * confirmees de comptes actifs les recoivent ; le contenu ne cite aucune coordonnee.
 */
public class NotificationService {

  static final String SUJET_NOUVELLE_OFFRE = "Nouvelle offre sur votre demande";
  static final String SUJET_OFFRE_ACCEPTEE = "Votre offre a ete acceptee";

  private final UtilisateurRepository utilisateurRepository;
  private final ProfilArtisanRepository profilArtisanRepository;
  private final Courriel courriel;
  private final LiensApplication liens;

  public NotificationService(
      UtilisateurRepository utilisateurRepository,
      ProfilArtisanRepository profilArtisanRepository,
      Courriel courriel,
      LiensApplication liens) {
    this.utilisateurRepository = utilisateurRepository;
    this.profilArtisanRepository = profilArtisanRepository;
    this.courriel = courriel;
    this.liens = liens;
  }

  public void nouvelleOffre(Long clientId, Long demandeId) {
    envoyer(
        clientId,
        SUJET_NOUVELLE_OFFRE,
        "Bonjour,\n\nUn artisan a fait une offre sur votre demande n° "
            + demandeId
            + ".\nConsultez-la ici : "
            + liens.demandeClient(demandeId)
            + "\n");
  }

  public void offreAcceptee(Long profilArtisanId, Long missionId) {
    profilArtisanRepository
        .trouverParId(profilArtisanId)
        .map(ProfilArtisan::getUtilisateurId)
        .ifPresent(utilisateurId -> envoyerAcceptation(utilisateurId, missionId));
  }

  private void envoyerAcceptation(Long utilisateurId, Long missionId) {
    envoyer(
        utilisateurId,
        SUJET_OFFRE_ACCEPTEE,
        "Bonjour,\n\nUn client a accepte votre offre : la mission n° "
            + missionId
            + " est creee.\nConsultez-la ici : "
            + liens.missionArtisan(missionId)
            + "\n");
  }

  private void envoyer(Long utilisateurId, String sujet, String corps) {
    utilisateurRepository
        .trouverParId(utilisateurId)
        .filter(u -> u.getStatut() == StatutUtilisateur.ACTIF && u.estEmailConfirme())
        .ifPresent(u -> courriel.envoyer(new MessageCourriel(u.getEmail(), sujet, corps)));
  }
}
