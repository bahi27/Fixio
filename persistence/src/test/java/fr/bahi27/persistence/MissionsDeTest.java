package fr.bahi27.persistence;

import java.util.concurrent.atomic.AtomicLong;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Lignes d'une mission complete (client, artisan, demande, offre, mission), inserees en SQL pour
 * les tests des modules qui s'appuient sur une mission : avis, messages, notifications.
 */
public final class MissionsDeTest {

  /** Identifiants utiles d'une mission creee : utilisateurs, profil de l'artisan et mission. */
  public record MissionCreee(Long clientId, Long artisanId, Long profilId, Long missionId) {}

  private static final AtomicLong COMPTEUR = new AtomicLong(30_000_000_000_000L);

  private final JdbcTemplate jdbcTemplate;

  public MissionsDeTest(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /** Vide d'abord les tables propres au test, puis celles de la mission. */
  public void vider(String... tablesDuTest) {
    for (String table : tablesDuTest) {
      jdbcTemplate.update("DELETE FROM " + table);
    }
    for (String table : new String[] {"mission", "offre", "demande", "profil_artisan"}) {
      jdbcTemplate.update("DELETE FROM " + table);
    }
    jdbcTemplate.update("DELETE FROM adresse");
    jdbcTemplate.update("DELETE FROM utilisateur");
  }

  public MissionCreee creer(String statut) {
    Long client = utilisateur("CLIENT");
    Long artisan = utilisateur("ARTISAN");
    Long profil = profil(artisan);
    Long offre = offre(client, profil);
    jdbcTemplate.update(
        "INSERT INTO mission (offre_id, prix_final_centimes, rue, code_postal, ville, pays,"
            + " statut, version, cree_le, modifie_le)"
            + " VALUES (?, 45000, '1 rue Test', '75011', 'Paris', 'France', ?, 0, now(), now())",
        offre,
        statut);
    return new MissionCreee(client, artisan, profil, dernierId("mission"));
  }

  public Long utilisateur(String role) {
    jdbcTemplate.update(
        "INSERT INTO utilisateur (email, mot_de_passe_hash, nom, prenom, role, statut, cree_le,"
            + " modifie_le) VALUES (?, 'hash', 'Nom', 'Prenom', ?, 'ACTIF', now(), now())",
        "mission" + COMPTEUR.incrementAndGet() + "@exemple.fr",
        role);
    return dernierId("utilisateur");
  }

  private Long profil(Long artisan) {
    jdbcTemplate.update(
        "INSERT INTO profil_artisan (utilisateur_id, nom_affichage, numero_siret,"
            + " ville_intervention, ville_normalisee, disponible, statut_verification,"
            + " note_moyenne, nombre_avis, cree_le, modifie_le)"
            + " VALUES (?, 'Artisan', ?, 'Paris', 'paris', true, 'VERIFIE', 0, 0, now(), now())",
        artisan,
        String.valueOf(COMPTEUR.incrementAndGet()));
    return dernierId("profil_artisan");
  }

  private Long offre(Long client, Long profil) {
    jdbcTemplate.update(
        "INSERT INTO demande (client_id, specialite_id, adresse_id, code_postal, ville, titre,"
            + " description, budget_min_centimes, budget_max_centimes, urgence,"
            + " date_intervention_souhaitee, statut, version, cree_le, modifie_le)"
            + " VALUES (?, (SELECT min(id) FROM specialite), 1, '75011', 'Paris', 'Titre',"
            + " 'Description', 1, 2, 'NORMALE', now(), 'ATTRIBUEE', 0, now(), now())",
        client);
    jdbcTemplate.update(
        "INSERT INTO offre (demande_id, artisan_id, prix_propose_centimes, duree_estimee_heures,"
            + " date_expiration, statut, version, cree_le, modifie_le)"
            + " VALUES (?, ?, 45000, 2, now(), 'ACCEPTEE', 0, now(), now())",
        dernierId("demande"),
        profil);
    return dernierId("offre");
  }

  /** Les tests d'une classe sont seuls sur leur base : le plus grand id est le dernier cree. */
  private Long dernierId(String table) {
    return jdbcTemplate.queryForObject("SELECT max(id) FROM " + table, Long.class);
  }
}
