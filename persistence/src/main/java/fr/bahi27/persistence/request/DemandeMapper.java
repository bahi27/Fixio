package fr.bahi27.persistence.request;

import fr.bahi27.domain.request.Demande;
import fr.bahi27.domain.request.LieuDemande;
import fr.bahi27.domain.request.NiveauUrgence;
import fr.bahi27.domain.request.StatutDemande;

/** Conversion ecrite a la main entre l'entite JPA et l'objet du domaine. */
final class DemandeMapper {

  private DemandeMapper() {}

  static Demande versDomaine(DemandeEntity entity) {
    Demande demande = reconstituer(entity);
    demande.preciserMetier(entity.getPrecisionMetier());
    return demande;
  }

  private static Demande reconstituer(DemandeEntity entity) {
    return new Demande(
        entity.getId(),
        entity.getClientId(),
        entity.getSpecialiteId(),
        new LieuDemande(entity.getAdresseId(), entity.getCodePostal(), entity.getVille()),
        entity.getTitre(),
        entity.getDescription(),
        entity.getBudgetMinCentimes(),
        entity.getBudgetMaxCentimes(),
        NiveauUrgence.valueOf(entity.getUrgence()),
        entity.getDateInterventionSouhaitee(),
        StatutDemande.valueOf(entity.getStatut()),
        entity.getCreeLe(),
        entity.getModifieLe(),
        entity.getMasqueeLe());
  }

  static DemandeEntity versEntite(Demande demande) {
    DemandeEntity entite = nouvelleEntite(demande);
    entite.definirMasquage(demande.getMasqueeLe());
    entite.definirPrecisionMetier(demande.getPrecisionMetier());
    return entite;
  }

  private static DemandeEntity nouvelleEntite(Demande demande) {
    return new DemandeEntity(
        demande.getId(),
        demande.getClientId(),
        demande.getSpecialiteId(),
        demande.getAdresseId(),
        demande.getCodePostal(),
        demande.getVille(),
        demande.getTitre(),
        demande.getDescription(),
        demande.getBudgetMinCentimes(),
        demande.getBudgetMaxCentimes(),
        demande.getUrgence().name(),
        demande.getDateInterventionSouhaitee(),
        demande.getStatut().name(),
        demande.getCreeLe(),
        demande.getModifieLe());
  }
}
