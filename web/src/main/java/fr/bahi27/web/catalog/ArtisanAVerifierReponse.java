package fr.bahi27.web.catalog;

import fr.bahi27.domain.catalog.ProfilArtisan;
import fr.bahi27.domain.catalog.ResultatAnnuaire;
import fr.bahi27.domain.catalog.StatutVerification;
import java.time.Instant;

/** Ce dont l'ADMIN a besoin pour verifier une entreprise : jamais l'email ni le telephone. */
public record ArtisanAVerifierReponse(
    Long id,
    String nomAffichage,
    String numeroSiret,
    String villeIntervention,
    String description,
    StatutVerification statutVerification,
    ResultatAnnuaire resultatAnnuaire,
    Instant creeLe) {

  public static ArtisanAVerifierReponse depuis(ProfilArtisan profil) {
    return new ArtisanAVerifierReponse(
        profil.getId(),
        profil.getNomAffichage(),
        profil.getNumeroSiret(),
        profil.getVilleIntervention(),
        profil.getDescription(),
        profil.getStatutVerification(),
        profil.getSuivi().annuaire(),
        profil.getCreeLe());
  }
}
