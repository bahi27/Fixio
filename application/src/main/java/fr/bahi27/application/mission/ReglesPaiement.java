package fr.bahi27.application.mission;

import java.util.function.Consumer;

/**
 * Ce que le paiement impose aux missions. Fourni par le module de paiement, qui depend des missions
 * ; les missions, elles, ne dependent pas du paiement.
 */
public final class ReglesPaiement {

  /** Aucun paiement exige : sans prestataire configure. */
  public static final ReglesPaiement AUCUNE = new ReglesPaiement(missionId -> {}, missionId -> {});

  private final Consumer<Long> avantDemarrage;
  private final Consumer<Long> apresAnnulation;

  /**
   * @param avantDemarrage leve une RegleMetierException si la mission n'est pas payee ; appele dans
   *     la transaction du demarrage
   * @param apresAnnulation rembourse un paiement recu ; appele apres la transaction de l'annulation
   */
  public ReglesPaiement(Consumer<Long> avantDemarrage, Consumer<Long> apresAnnulation) {
    this.avantDemarrage = avantDemarrage;
    this.apresAnnulation = apresAnnulation;
  }

  void avantDemarrage(Long missionId) {
    avantDemarrage.accept(missionId);
  }

  void apresAnnulation(Long missionId) {
    apresAnnulation.accept(missionId);
  }
}
