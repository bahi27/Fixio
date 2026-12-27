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

/**
 * V23 sur une base déjà utilisée : un administrateur a créé « Chauffage » et changé une description
 * avant la migration. Rien ne doit échouer, ni changer d'identifiant.
 */
@Testcontainers
class MigrationCatalogueTest {

  @Container static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  private static JdbcTemplate base;
  private static long electricite;
  private static long debouchage;
  private static long chauffage;

  @BeforeAll
  static void migrerUneBaseQuiContientDejaDesDonnees() {
    PGSimpleDataSource source = new PGSimpleDataSource();
    source.setUrl(postgres.getJdbcUrl());
    source.setUser(postgres.getUsername());
    source.setPassword(postgres.getPassword());
    base = new JdbcTemplate(source);
    migrer(source, "22");
    electricite = identifiant("SELECT id FROM categorie_metier WHERE nom = 'Electricite'");
    debouchage = identifiant("SELECT id FROM specialite WHERE nom = 'Debouchage'");
    simulerUnAdministrateur();
    migrer(source, "latest");
  }

  private static void simulerUnAdministrateur() {
    base.update(
        "UPDATE categorie_metier SET description = 'Texte de l''administrateur'"
            + " WHERE nom = 'Peinture'");
    base.update(
        "INSERT INTO categorie_metier (nom, description, cree_le, modifie_le)"
            + " VALUES ('Chauffage', 'Créé à la main', now(), now())");
    chauffage = identifiant("SELECT id FROM categorie_metier WHERE nom = 'Chauffage'");
    base.update(
        "INSERT INTO specialite (categorie_id, nom, cree_le, modifie_le)"
            + " VALUES (?, 'Pompe à chaleur', now(), now())",
        chauffage);
  }

  private static void migrer(PGSimpleDataSource source, String version) {
    Flyway.configure().dataSource(source).target(version).load().migrate();
  }

  private static long identifiant(String requete) {
    return base.queryForObject(requete, Long.class);
  }

  private static String texte(String requete, Object... parametres) {
    return base.queryForObject(requete, String.class, parametres);
  }

  @Test
  void les_noms_prennent_leurs_accents_sans_changer_d_identifiant() {
    assertThat(texte("SELECT nom FROM categorie_metier WHERE id = ?", electricite))
        .isEqualTo("Électricité");
    assertThat(texte("SELECT nom FROM specialite WHERE id = ?", debouchage))
        .isEqualTo("Débouchage");
    assertThat(texte("SELECT description FROM specialite WHERE id = ?", debouchage))
        .isEqualTo("Débouchage de canalisation");
  }

  @Test
  void une_description_changee_par_un_administrateur_est_gardee() {
    assertThat(texte("SELECT description FROM categorie_metier WHERE nom = 'Peinture'"))
        .isEqualTo("Texte de l'administrateur");
  }

  @Test
  void un_domaine_deja_cree_est_garde_et_complete_sans_doublon() {
    assertThat(identifiant("SELECT count(*) FROM categorie_metier WHERE nom = 'Chauffage'"))
        .isEqualTo(1);
    assertThat(identifiant("SELECT id FROM categorie_metier WHERE nom = 'Chauffage'"))
        .isEqualTo(chauffage);
    assertThat(texte("SELECT description FROM categorie_metier WHERE id = ?", chauffage))
        .isEqualTo("Créé à la main");
    assertThat(
            base.queryForObject(
                "SELECT count(*) FROM specialite WHERE categorie_id = ?", Long.class, chauffage))
        .isEqualTo(5); // dont son metier general, ajoute par V26
  }

  @Test
  void les_neuf_nouveaux_domaines_ont_chacun_des_metiers() {
    // 15 domaines, plus la categorie Autre ajoutee par V27.
    assertThat(identifiant("SELECT count(*) FROM categorie_metier")).isEqualTo(16);
    assertThat(
            identifiant(
                "SELECT count(*) FROM categorie_metier c WHERE NOT EXISTS"
                    + " (SELECT 1 FROM specialite s WHERE s.categorie_id = c.id)"))
        .isZero();
  }
}
