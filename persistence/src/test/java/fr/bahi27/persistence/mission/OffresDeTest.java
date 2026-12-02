package fr.bahi27.persistence.mission;

import java.util.concurrent.atomic.AtomicLong;
import org.springframework.jdbc.core.JdbcTemplate;

/** Lignes des autres modules (compte, profil, demande, offre) dont une mission a besoin. */
final class OffresDeTest {

  private static final AtomicLong COMPTEUR = new AtomicLong(20_000_000_000_000L);

  private final JdbcTemplate jdbcTemplate;

  OffresDeTest(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  void viderLesTables() {
    for (String table : new String[] {"mission", "offre", "demande", "profil_artisan"}) {
      jdbcTemplate.update("DELETE FROM " + table);
    }
    jdbcTemplate.update("DELETE FROM utilisateur");
  }

  Long creerUtilisateur(String role) {
    jdbcTemplate.update(
        "INSERT INTO utilisateur (email, mot_de_passe_hash, nom, prenom, role, statut, cree_le,"
            + " modifie_le) VALUES (?, 'hash', 'Nom', 'Prenom', ?, 'ACTIF', now(), now())",
        "utilisateur" + COMPTEUR.incrementAndGet() + "@exemple.fr",
        role);
    return dernierId("utilisateur");
  }

  /** Rend l'identifiant de l'utilisateur, pas celui de son profil. */
  Long creerArtisan() {
    Long utilisateurId = creerUtilisateur("ARTISAN");
    jdbcTemplate.update(
        "INSERT INTO profil_artisan (utilisateur_id, nom_affichage, numero_siret,"
            + " ville_intervention, ville_normalisee, disponible, statut_verification,"
            + " note_moyenne, nombre_avis, cree_le, modifie_le)"
            + " VALUES (?, 'Artisan', ?, 'Paris', 'paris', true, 'VERIFIE', 0, 0, now(), now())",
        utilisateurId,
        String.valueOf(COMPTEUR.incrementAndGet()));
    return utilisateurId;
  }

  Long creerOffre(Long clientId, Long artisanUtilisateurId) {
    jdbcTemplate.update(
        "INSERT INTO demande (client_id, specialite_id, adresse_id, code_postal, ville, titre,"
            + " description, budget_min_centimes, budget_max_centimes, urgence,"
            + " date_intervention_souhaitee, statut, version, cree_le, modifie_le)"
            + " VALUES (?, (SELECT min(id) FROM specialite), 1, '75011', 'Paris', 'Titre',"
            + " 'Description', 1, 2, 'NORMALE', now(), 'ATTRIBUEE', 0, now(), now())",
        clientId);
    jdbcTemplate.update(
        "INSERT INTO offre (demande_id, artisan_id, prix_propose_centimes, duree_estimee_heures,"
            + " date_expiration, statut, version, cree_le, modifie_le)"
            + " VALUES (?, (SELECT id FROM profil_artisan WHERE utilisateur_id = ?), 45000, 2,"
            + " now(), 'ACCEPTEE', 0, now(), now())",
        dernierId("demande"),
        artisanUtilisateurId);
    return dernierId("offre");
  }

  /** Les tests de cette classe sont seuls sur leur base : le plus grand id est le dernier cree. */
  private Long dernierId(String table) {
    return jdbcTemplate.queryForObject("SELECT max(id) FROM " + table, Long.class);
  }
}
