package fr.bahi27.persistence.catalog;

import fr.bahi27.domain.catalog.MoyenPaiement;
import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.StatutVerification;
import fr.bahi27.domain.catalog.SuiviVerification;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Conversion ecrite a la main entre l'entite JPA et l'objet du domaine. */
final class ProfilArtisanMapper {

  private ProfilArtisanMapper() {}

  static ProfilArtisan versDomaine(
      ProfilArtisanEntity entity, List<ArtisanSpecialiteEntity> specialites) {
    ProfilArtisan profil = sansMoyensPaiement(entity, specialites);
    profil.choisirMoyensPaiement(lireMoyens(entity.getMoyensPaiement()));
    return profil;
  }

  /** Les moyens sont gardes en une colonne : 'VIREMENT,CHEQUE'. */
  private static List<MoyenPaiement> lireMoyens(String colonne) {
    return Arrays.stream(colonne.split(","))
        .filter(nom -> !nom.isBlank())
        .map(MoyenPaiement::valueOf)
        .toList();
  }

  private static String ecrireMoyens(Set<MoyenPaiement> moyens) {
    return moyens.stream().sorted().map(Enum::name).collect(Collectors.joining(","));
  }

  private static ProfilArtisan sansMoyensPaiement(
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
    entite.definirMoyensPaiement(ecrireMoyens(profil.getMoyensPaiement()));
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
