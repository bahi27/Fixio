package fr.bahi27.app.support;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Cree des comptes de chaque role par l'API (ou en base pour l'ADMIN) et rend leur jeton. */
public final class ComptesDeTest {

  public static final String MOT_DE_PASSE = "motdepasse-solide";

  private static final Pattern JETON = Pattern.compile("\"jeton\":\"([^\"]+)\"");
  private static final Pattern PREMIER_ID = Pattern.compile("\"id\":(\\d+)");

  private final RequetesHttp requetes;
  private final UtilisateurRepository utilisateurRepository;
  private final PasswordHasher passwordHasher;

  public ComptesDeTest(
      RequetesHttp requetes,
      UtilisateurRepository utilisateurRepository,
      PasswordHasher passwordHasher) {
    this.requetes = requetes;
    this.utilisateurRepository = utilisateurRepository;
    this.passwordHasher = passwordHasher;
  }

  public String inscrireEtConnecter(String email, String role) throws Exception {
    return inscrireEtConnecter(email, role, "Dupont", "Jean", "0611223344");
  }

  /** Identite choisie : utile pour verifier qu'elle n'apparait jamais dans une reponse. */
  public String inscrireEtConnecter(
      String email, String role, String nom, String prenom, String telephone) throws Exception {
    HttpResponse<String> creation =
        requetes.envoyer(
            "POST",
            "/api/auth/inscription",
            """
            {"email":"%s","motDePasse":"%s","nom":"%s","prenom":"%s",
             "telephone":"%s","role":"%s"}
            """
                .formatted(email, MOT_DE_PASSE, nom, prenom, telephone, role),
            null);
    assertThat(creation.statusCode()).isEqualTo(201);
    return connecter(email);
  }

  public String connecterAdministrateur(String email) throws Exception {
    utilisateurRepository.sauvegarder(
        new Utilisateur(
            email, passwordHasher.hacher(MOT_DE_PASSE), "Admin", "Super", null, Role.ADMIN));
    return connecter(email);
  }

  /** Ajoute une adresse au compte et rend son identifiant. */
  public Long ajouterAdresse(String jeton, String rue, String codePostal, String ville)
      throws Exception {
    HttpResponse<String> reponse =
        requetes.envoyer(
            "POST",
            "/api/utilisateurs/moi/adresses",
            """
            {"rue":"%s","codePostal":"%s","ville":"%s","pays":"France","parDefaut":true}
            """
                .formatted(rue, codePostal, ville),
            jeton);
    assertThat(reponse.statusCode()).isEqualTo(201);
    return premierId(reponse.body());
  }

  /**
   * Inscrit un artisan avec un profil sur une specialite, qui accepte virement et cheque. S'il doit
   * etre verifie, un ADMIN le verifie par l'API. Rend son jeton.
   */
  public String creerArtisan(String email, Long specialiteId, boolean verifie) throws Exception {
    return creerArtisan(email, specialiteId, verifie, "Dupont", "Jean", "0611223344");
  }

  /** Meme chose avec une identite legale choisie, pour verifier qu'elle ne sort jamais. */
  public String creerArtisan(
      String email, Long specialiteId, boolean verifie, String nom, String prenom, String telephone)
      throws Exception {
    String jeton = inscrireEtConnecter(email, "ARTISAN", nom, prenom, telephone);
    HttpResponse<String> profil =
        requetes.envoyer(
            "POST",
            "/api/artisans/moi/profil",
            """
            {"nomAffichage":"Artisan Test","numeroSiret":"%s","villeIntervention":"Lyon",
             "description":null}
            """
                .formatted(SiretsDeTest.unique()),
            jeton);
    assertThat(profil.statusCode()).isEqualTo(201);
    HttpResponse<String> specialites =
        requetes.envoyer(
            "PUT",
            "/api/artisans/moi/profil/specialites",
            """
            {"specialites":[{"specialiteId":%d,"tarifHoraireIndicatifCentimes":4500,
             "anneesExperience":3}]}
            """
                .formatted(specialiteId),
            jeton);
    assertThat(specialites.statusCode()).isEqualTo(200);
    HttpResponse<String> moyens =
        requetes.envoyer(
            "PUT",
            "/api/artisans/moi/profil/moyens-paiement",
            "{\"moyensPaiement\":[\"VIREMENT\",\"CHEQUE\"]}",
            jeton);
    assertThat(moyens.statusCode()).isEqualTo(200);
    if (verifie) {
      verifierParUnAdministrateur(premierId(profil.body()));
    }
    return jeton;
  }

  private void verifierParUnAdministrateur(Long profilId) throws Exception {
    String admin = connecterAdministrateur("admin" + System.nanoTime() + "@exemple.fr");
    HttpResponse<String> verification =
        requetes.envoyer(
            "PUT",
            "/api/admin/artisans/" + profilId + "/verification",
            "{\"statut\":\"VERIFIE\"}",
            admin);
    assertThat(verification.statusCode()).isEqualTo(200);
  }

  /**
   * Specialites du catalogue, dans l'ordre alphabetique de la premiere page, sans Autre : il exige
   * une precision (voir metierAutre).
   */
  public Long specialite(int rang) throws Exception {
    return Long.valueOf(specialitesSansAutre().get(rang)[0]);
  }

  /** Une specialite d'une autre categorie que specialite(0) : un artisan ne voit pas les deux. */
  public Long specialiteDUneAutreCategorie() throws Exception {
    List<String[]> toutes = specialitesSansAutre();
    String premiere = toutes.getFirst()[1];
    return toutes.stream()
        .filter(specialite -> !specialite[1].equals(premiere))
        .map(specialite -> Long.valueOf(specialite[0]))
        .findFirst()
        .orElseThrow();
  }

  /** Identifiant et categorie de chaque specialite de la premiere page, Autre exclu. */
  private List<String[]> specialitesSansAutre() throws Exception {
    HttpResponse<String> reponse =
        requetes.envoyer("GET", "/api/specialites?taille=50", null, null);
    assertThat(reponse.statusCode()).isEqualTo(200);
    Matcher matcher =
        Pattern.compile("\"id\":(\\d+),\"categorieId\":(\\d+),\"nom\":\"([^\"]*)\"")
            .matcher(reponse.body());
    List<String[]> specialites = new ArrayList<>();
    while (matcher.find()) {
      if (!matcher.group(3).equals("Autre")) {
        specialites.add(new String[] {matcher.group(1), matcher.group(2)});
      }
    }
    return specialites;
  }

  /** Le metier general (ajoute par la migration V26) de la categorie de cette specialite. */
  public Long metierGeneralDe(Long specialiteId) throws Exception {
    String toutes = requetes.envoyer("GET", "/api/specialites?taille=50", null, null).body();
    Matcher categorie =
        Pattern.compile("\\{\"id\":" + specialiteId + ",\"categorieId\":(\\d+)").matcher(toutes);
    assertThat(categorie.find()).isTrue();
    String siennes =
        requetes
            .envoyer("GET", "/api/specialites?categorieId=" + categorie.group(1), null, null)
            .body();
    Matcher generale = Pattern.compile("\"id\":(\\d+)[^{}]*\"generale\":true").matcher(siennes);
    assertThat(generale.find()).isTrue();
    return Long.valueOf(generale.group(1));
  }

  /** Le metier Autre (migration V27) : son nom le place sur la premiere page du catalogue. */
  public Long metierAutre() throws Exception {
    String toutes = requetes.envoyer("GET", "/api/specialites?taille=50", null, null).body();
    Matcher autre =
        Pattern.compile("\"id\":(\\d+),\"categorieId\":\\d+,\"nom\":\"Autre\"").matcher(toutes);
    assertThat(autre.find()).isTrue();
    return Long.valueOf(autre.group(1));
  }

  public static Long premierId(String corps) {
    Matcher matcher = PREMIER_ID.matcher(corps);
    assertThat(matcher.find()).as("identifiant dans " + corps).isTrue();
    return Long.valueOf(matcher.group(1));
  }

  public String connecter(String email) throws Exception {
    HttpResponse<String> connexion =
        requetes.envoyer(
            "POST",
            "/api/auth/connexion",
            """
            {"email":"%s","motDePasse":"%s"}
            """
                .formatted(email, MOT_DE_PASSE),
            null);
    assertThat(connexion.statusCode()).isEqualTo(200);
    Matcher matcher = JETON.matcher(connexion.body());
    assertThat(matcher.find()).isTrue();
    return matcher.group(1);
  }
}
