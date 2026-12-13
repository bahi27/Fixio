package fr.bahi27.persistence.catalog;

import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.StatutVerification;
import fr.bahi27.domain.catalog.SuiviVerification;
import java.util.List;

/** Conversion ecrite a la main entre l'entite JPA et l'objet du domaine. */
final class ProfilArtisanMapper {

  private ProfilArtisanMapper() {}

  static ProfilArtisan versDomaine(
      ProfilArtisanEntity entity, List<ArtisanSpecialiteEntity> specialites) {
    return new ProfilArtisan(
        entity.getId(),
        entity.getUtilisateurId(),
        entity.getNomAffichage(),
        entity.getNumeroSiret(),
        entity.getVilleIntervention(),
        entity.getDescription(),
        entity.isDisponible(),
        StatutVerification.valueOf(entity.getStatutVerification()),
        entity.getNoteMoyenne(),
        entity.getNombreAvis(),
        entity.getCreeLe(),
        entity.getModifieLe(),
        specialites.stream().map(ArtisanSpecialiteMapper::versDomaine).toList(),
        new SuiviVerification(
            ResultatAnnuaire.valueOf(entity.getResultatAnnuaire()),
            entity.getMotifRefus(),
            entity.getDecideLe()));
  }

  static ProfilArtisanEntity versEntite(ProfilArtisan profil) {
    ProfilArtisanEntity entite = sansSuivi(profil);
    SuiviVerification suivi = profil.getSuivi();
    entite.definirSuivi(suivi.annuaire().name(), suivi.motifRefus(), suivi.decideLe());
    return entite;
  }

  private static ProfilArtisanEntity sansSuivi(ProfilArtisan profil) {
    return new ProfilArtisanEntity(
        profil.getId(),
        profil.getUtilisateurId(),
        profil.getNomAffichage(),
        profil.getNumeroSiret(),
        profil.getVilleIntervention(),
        profil.getVilleNormalisee(),
        profil.getDescription(),
        profil.estDisponible(),
        profil.getStatutVerification().name(),
        profil.getNoteMoyenne(),
        profil.getNombreAvis(),
        profil.getCreeLe(),
        profil.getModifieLe());
  }
}
