package fr.bahi27.web.rgpd;

import fr.bahi27.application.rgpd.DonneesPersonnelles;
import fr.bahi27.application.rgpd.EchangesPersonnels;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.messaging.MessageMission;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.notification.PreferencesNotification;
import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.Offre;
import fr.bahi27.domain.review.Avis;
import fr.bahi27.domain.user.Adresse;
import fr.bahi27.domain.user.Utilisateur;
import java.time.Instant;
import java.util.List;

/**
 * Export RGPD du titulaire : ses propres donnees seulement. Les missions ne donnent que la ville :
 * pour un artisan, la rue est celle du client. Les avis et messages n'exposent jamais l'identite de
 * l'autre participant.
 */
public record ExportDonneesReponse(
    Instant exporteLe,
    Compte compte,
    List<AdresseExportee> adresses,
    ProfilExporte profilArtisan,
    List<DemandeExportee> demandes,
    List<OffreExportee> offres,
    List<MissionExportee> missions,
    Echanges echanges) {

  public static ExportDonneesReponse depuis(DonneesPersonnelles donnees, Instant maintenant) {
    return new ExportDonneesReponse(
        maintenant,
        Compte.depuis(donnees.compte(), donnees.photo()),
        donnees.adresses().stream().map(AdresseExportee::depuis).toList(),
        donnees.profilArtisan().map(ProfilExporte::depuis).orElse(null),
        donnees.demandes().stream().map(DemandeExportee::depuis).toList(),
        donnees.offres().stream().map(OffreExportee::depuis).toList(),
        donnees.missions().stream().map(MissionExportee::depuis).toList(),
        Echanges.depuis(donnees.echanges()));
  }

  public record Echanges(
      List<AvisExporte> avisDonnes,
      List<AvisExporte> avisRecus,
      List<MessageExporte> messages,
      PreferencesExportees preferences) {
    static Echanges depuis(EchangesPersonnels.Export e) {
      return new Echanges(
          e.avisDonnes().stream().map(AvisExporte::depuis).toList(),
          e.avisRecus().stream().map(AvisExporte::depuis).toList(),
          e.messages().stream().map(MessageExporte::depuis).toList(),
          PreferencesExportees.depuis(e.preferences()));
    }
  }

  public record AvisExporte(
      Long id, Long missionId, int note, String commentaire, boolean masque, Instant creeLe) {
    static AvisExporte depuis(Avis a) {
      return new AvisExporte(
          a.getId(),
          a.getMissionId(),
          a.getNote(),
          a.getCommentaire(),
          !a.estVisible(),
          a.getCreeLe());
    }
  }

  public record MessageExporte(Long id, Long missionId, String contenu, Instant creeLe) {
    static MessageExporte depuis(MessageMission m) {
      return new MessageExporte(m.getId(), m.getMissionId(), m.getContenu(), m.getCreeLe());
    }
  }

  public record PreferencesExportees(
      boolean courrielOffres, boolean courrielMessages, boolean courrielMissions) {
    static PreferencesExportees depuis(PreferencesNotification p) {
      return new PreferencesExportees(
          p.isCourrielOffres(), p.isCourrielMessages(), p.isCourrielMissions());
    }
  }

  public record Compte(
      String email,
      String nom,
      String prenom,
      String telephone,
      String role,
      String statut,
      Instant emailConfirmeLe,
      Instant creeLe,
      String photo) {
    static Compte depuis(Utilisateur u, String photo) {
      return new Compte(
          u.getEmail(),
          u.getNom(),
          u.getPrenom(),
          u.getTelephone(),
          u.getRole().name(),
          u.getStatut().name(),
          u.getEmailConfirmeLe(),
          u.getCreeLe(),
          photo);
    }
  }

  public record AdresseExportee(
      String rue, String codePostal, String ville, String pays, boolean parDefaut) {
    static AdresseExportee depuis(Adresse a) {
      return new AdresseExportee(
          a.getRue(), a.getCodePostal(), a.getVille(), a.getPays(), a.estParDefaut());
    }
  }

  public record ProfilExporte(
      String nomAffichage,
      String numeroSiret,
      String villeIntervention,
      String description,
      String statutVerification) {
    static ProfilExporte depuis(ProfilArtisan p) {
      return new ProfilExporte(
          p.getNomAffichage(),
          p.getNumeroSiret(),
          p.getVilleIntervention(),
          p.getDescription(),
          p.getStatutVerification().name());
    }
  }

  public record DemandeExportee(
      Long id,
      String titre,
      String description,
      String statut,
      String codePostal,
      String ville,
      Long budgetMinCentimes,
      Long budgetMaxCentimes,
      Instant creeLe) {
    static DemandeExportee depuis(Demande d) {
      return new DemandeExportee(
          d.getId(),
          d.getTitre(),
          d.getDescription(),
          d.getStatut().name(),
          d.getCodePostal(),
          d.getVille(),
          d.getBudgetMinCentimes(),
          d.getBudgetMaxCentimes(),
          d.getCreeLe());
    }
  }

  public record OffreExportee(
      Long id,
      Long demandeId,
      Long prixProposeCentimes,
      String description,
      String statut,
      Instant creeLe) {
    static OffreExportee depuis(Offre o) {
      return new OffreExportee(
          o.getId(),
          o.getDemandeId(),
          o.getPrixProposeCentimes(),
          o.getDescription(),
          o.getStatut().name(),
          o.getCreeLe());
    }
  }

  public record MissionExportee(
      Long id,
      String statut,
      Long prixFinalCentimes,
      String codePostal,
      String ville,
      Instant datePlanifiee,
      Instant creeLe) {
    static MissionExportee depuis(Mission m) {
      return new MissionExportee(
          m.getId(),
          m.getStatut().name(),
          m.getPrixFinalCentimes(),
          m.getAdresse().codePostal(),
          m.getAdresse().ville(),
          m.getDatePlanifiee(),
          m.getCreeLe());
    }
  }
}
