package fr.bahi27.web.common;

/** Adresses des photos de profil mises dans les reponses, null quand la personne n'en a pas. */
public final class AdressePhoto {

  private AdressePhoto() {}

  public static String laSienne(String version) {
    return avecVersion("/api/utilisateurs/moi/photo", version);
  }

  public static String artisanDeLOffre(Long demandeId, Long offreId, String version) {
    return avecVersion(
        "/api/clients/moi/demandes/" + demandeId + "/offres/" + offreId + "/photo", version);
  }

  public static String clientDeLaMission(Long missionId, String version) {
    return avecVersion("/api/artisans/moi/missions/" + missionId + "/photo", version);
  }

  private static String avecVersion(String chemin, String version) {
    return version == null ? null : chemin + "?v=" + version;
  }
}
