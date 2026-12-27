package fr.bahi27.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.postgresql.ds.PGSimpleDataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Les migrations du site simplifie (V25 et suivantes) sur une base qui a deja des donnees. */
@Testcontainers
class MigrationPlusSimpleTest {

  @Container static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  private static JdbcTemplate base;
  private static long profil;

  @BeforeAll
  static void migrerUneBaseQuiContientDejaDesDonnees() {
    PGSimpleDataSource source = new PGSimpleDataSource();
    source.setUrl(postgres.getJdbcUrl());
    source.setUser(postgres.getUsername());
    source.setPassword(postgres.getPassword());
    base = new JdbcTemplate(source);
    migrer(source, "24");
    profil = creerUnArtisan();
    migrer(source, "latest");
  }

  private static long creerUnArtisan() {
    base.update(
        "INSERT INTO utilisateur (email, mot_de_passe_hash, nom, prenom, role, statut, cree_le,"
            + " modifie_le) VALUES ('artisan@exemple.fr', 'h', 'Durand', 'Luc', 'ARTISAN',"
            + " 'ACTIF', now(), now())");
    base.update(
        "INSERT INTO profil_artisan (utilisateur_id, nom_affichage, numero_siret,"
            + " ville_intervention, ville_normalisee, disponible, statut_verification,"
            + " note_moyenne, nombre_avis, cree_le, modifie_le)"
            + " SELECT id, 'Plomberie Durand', '73282932000074', 'Lyon', 'lyon', true,"
            + " 'VERIFIE', 0, 0, now(), now() FROM utilisateur",
        new Object[0]);
    base.update(
        "INSERT INTO artisan_specialite (profil_artisan_id, specialite_id,"
            + " tarif_horaire_indicatif_centimes, annees_experience, cree_le, modifie_le)"
            + " SELECT p.id, s.id, 5000, 3, now(), now() FROM profil_artisan p, specialite s"
            + " WHERE s.nom = 'Fuite d''eau'");
    return base.queryForObject("SELECT id FROM profil_artisan", Long.class);
  }

  private static void migrer(PGSimpleDataSource source, String version) {
    Flyway.configure().dataSource(source).target(version).load().migrate();
  }

  @Test
  void un_artisan_existant_n_a_encore_choisi_aucun_moyen_de_paiement() {
    assertThat(
            base.queryForObject(
                "SELECT moyens_paiement FROM profil_artisan WHERE id = ?", String.class, profil))
        .isEmpty();
  }

  @Test
  void le_metier_autre_existe_et_les_demandes_et_metiers_d_artisan_acceptent_une_precision() {
    assertThat(
            base.queryForObject(
                "SELECT count(*) FROM specialite WHERE nom = 'Autre' AND generale", Integer.class))
        .isEqualTo(1);
    assertThat(
            base.queryForObject(
                "SELECT precision_metier FROM artisan_specialite WHERE profil_artisan_id = ?",
                String.class,
                profil))
        .isNull();
  }

  @Test
  void chaque_categorie_a_un_seul_metier_general_et_les_metiers_precis_restent() {
    assertThat(
            base.queryForObject(
                "SELECT count(*) FROM categorie_metier c WHERE 1 <> (SELECT count(*) FROM"
                    + " specialite s WHERE s.categorie_id = c.id AND s.generale)",
                Integer.class))
        .isZero();
    assertThat(
            base.queryForObject(
                "SELECT s.nom FROM artisan_specialite a JOIN specialite s ON s.id = a.specialite_id"
                    + " WHERE a.profil_artisan_id = ?",
                String.class,
                profil))
        .isEqualTo("Fuite d'eau");
  }
}
