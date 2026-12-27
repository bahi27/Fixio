package fr.bahi27.domain.catalog;

import fr.bahi27.domain.common.RegleMetierException;
import java.time.Instant;

/** Lien entre un profil artisan et une specialite, avec le tarif et l'experience de l'artisan. */
public class ArtisanSpecialite {

  private final Long id;
  private final Long specialiteId;
  private Long tarifHoraireIndicatifCentimes;
  private int anneesExperience;
  private String precisionMetier;
  private final Instant creeLe;
  private Instant modifieLe;

  public ArtisanSpecialite(
      Long specialiteId, Long tarifHoraireIndicatifCentimes, int anneesExperience) {
    this(
        null,
        specialiteId,
        tarifHoraireIndicatifCentimes,
        anneesExperience,
        Instant.now(),
        Instant.now());
  }

  /** Reconstitue un lien deja enregistre, identifiant et dates compris. */
  public ArtisanSpecialite(
      Long id,
      Long specialiteId,
      Long tarifHoraireIndicatifCentimes,
      int anneesExperience,
      Instant creeLe,
      Instant modifieLe) {
    if (specialiteId == null) {
      throw new RegleMetierException("La specialite est obligatoire");
    }
    this.id = id;
    this.specialiteId = specialiteId;
    this.tarifHoraireIndicatifCentimes = exigerTarifPositif(tarifHoraireIndicatifCentimes);
    this.anneesExperience = exigerAnneesPositives(anneesExperience);
    this.creeLe = creeLe;
    this.modifieLe = modifieLe;
  }

  public void modifier(Long nouveauTarifHoraireIndicatifCentimes, int nouvellesAnneesExperience) {
    this.tarifHoraireIndicatifCentimes = exigerTarifPositif(nouveauTarifHoraireIndicatifCentimes);
    this.anneesExperience = exigerAnneesPositives(nouvellesAnneesExperience);
    this.modifieLe = Instant.now();
  }

  private static Long exigerTarifPositif(Long tarif) {
    if (tarif == null || tarif <= 0) {
      throw new RegleMetierException("Le tarif indicatif doit etre superieur a zero");
    }
    return tarif;
  }

  /** Zero annee est accepte : un artisan qui debute doit pouvoir se decrire. */
  private static int exigerAnneesPositives(int anneesExperience) {
    if (anneesExperience < 0) {
      throw new RegleMetierException("Le nombre d'annees d'experience ne peut pas etre negatif");
    }
    return anneesExperience;
  }

  /** Le metier reel d'un artisan qui a choisi Autre, verifie par Specialite.verifierPrecision. */
  public void preciser(String precision) {
    precisionMetier = precision;
  }

  public String getPrecisionMetier() {
    return precisionMetier;
  }

  public Long getId() {
    return id;
  }

  public Long getSpecialiteId() {
    return specialiteId;
  }

  public Long getTarifHoraireIndicatifCentimes() {
    return tarifHoraireIndicatifCentimes;
  }

  public int getAnneesExperience() {
    return anneesExperience;
  }

  public Instant getCreeLe() {
    return creeLe;
  }

  public Instant getModifieLe() {
    return modifieLe;
  }
}
