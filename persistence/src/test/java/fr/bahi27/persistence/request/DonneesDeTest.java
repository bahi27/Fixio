package fr.bahi27.persistence.request;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.jdbc.core.JdbcTemplate;

/** Lignes des autres modules (utilisateur, profil artisan) dont les tests de request ont besoin. */
final class DonneesDeTest {

  private static final AtomicLong COMPTEUR = new AtomicLong(10_000_000_000_000L);

  private final JdbcTemplate jdbcTemplate;

  DonneesDeTest(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  void viderLesTables() {
    jdbcTemplate.update("DELETE FROM offre");
    jdbcTemplate.update("DELETE FROM piece_jointe");
    jdbcTemplate.update("DELETE FROM demande");
    jdbcTemplate.update("DELETE FROM profil_artisan");
    jdbcTemplate.update("DELETE FROM utilisateur");
  }

  Long creerUtilisateur(String role) {
    String email = "utilisateur" + COMPTEUR.incrementAndGet() + "@exemple.fr";
    jdbcTemplate.update(
        "INSERT INTO utilisateur (email, mot_de_passe_hash, nom, prenom, role, statut, cree_le,"
            + " modifie_le) VALUES (?, 'hash', 'Nom', 'Prenom', ?, 'ACTIF', now(), now())",
        email,
        role);
    return jdbcTemplate.queryForObject(
        "SELECT id FROM utilisateur WHERE email = ?", Long.class, email);
  }

  Long creerProfilArtisan() {
    Long utilisateurId = creerUtilisateur("ARTISAN");
    String siret = String.valueOf(COMPTEUR.incrementAndGet());
    jdbcTemplate.update(
        "INSERT INTO profil_artisan (utilisateur_id, nom_affichage, numero_siret,"
            + " ville_intervention, ville_normalisee, disponible, statut_verification,"
            + " note_moyenne, nombre_avis, cree_le, modifie_le)"
            + " VALUES (?, 'Artisan', ?, 'Paris', 'paris', true, 'VERIFIE', 0, 0, now(), now())",
        utilisateurId,
        siret);
    return jdbcTemplate.queryForObject(
        "SELECT id FROM profil_artisan WHERE numero_siret = ?", Long.class, siret);
  }

  /** Specialites de depart inserees par la migration V5. */
  List<Long> specialites() {
    return jdbcTemplate.queryForList("SELECT id FROM specialite ORDER BY id", Long.class);
  }
}
