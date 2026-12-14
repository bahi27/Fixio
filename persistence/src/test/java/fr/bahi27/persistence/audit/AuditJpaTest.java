package fr.bahi27.persistence.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.CibleAudit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.common.FiltreAudit;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.persistence.PersistenceTestConfiguration;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Le journal se lit avec des filtres, et ni l'application ni la base ne le modifient. */
@SpringBootTest(classes = PersistenceTestConfiguration.class)
@Testcontainers
class AuditJpaTest {

  private static final Instant DEBUT = Instant.parse("2026-12-01T08:00:00Z");
  private static final PageRequete PAGE = new PageRequete(0, 20);

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private AuditJpa audit;
  @Autowired private JdbcTemplate jdbcTemplate;

  @Test
  void enregistre_puis_relit_un_evenement_complet() {
    Long cible = cibleUnique();
    audit.enregistrer(
        EvenementAudit.nouveau(
            new Acteur(5L, "2001:db8::1"), ActionAudit.DEMANDE_MASQUEE, cible, "spam", DEBUT));

    EvenementAudit relu = parCible(CibleAudit.DEMANDE, cible).elements().getFirst();

    assertThat(relu.id()).isNotNull();
    assertThat(relu.acteurId()).isEqualTo(5L);
    assertThat(relu.action()).isEqualTo(ActionAudit.DEMANDE_MASQUEE);
    assertThat(relu.detail()).isEqualTo("spam");
    assertThat(relu.adresseIp()).isEqualTo("2001:db8::1");
    assertThat(relu.creeLe()).isEqualTo(DEBUT);
  }

  @Test
  void filtre_par_action_acteur_cible_et_periode_les_plus_recents_d_abord() {
    Long cible = cibleUnique();
    enregistrer(ActionAudit.UTILISATEUR_SUSPENDU, 1L, cible, DEBUT);
    enregistrer(ActionAudit.UTILISATEUR_REACTIVE, 1L, cible, DEBUT.plusSeconds(60));
    enregistrer(ActionAudit.UTILISATEUR_SUSPENDU, 2L, cible, DEBUT.plusSeconds(120));

    assertThat(parCible(CibleAudit.UTILISATEUR, cible).elements())
        .extracting(EvenementAudit::acteurId)
        .containsExactly(2L, 1L, 1L);
    assertThat(
            chercher(new FiltreAudit(ActionAudit.UTILISATEUR_SUSPENDU, 1L, null, cible, null, null))
                .total())
        .isEqualTo(1);
    assertThat(
            chercher(
                    new FiltreAudit(
                        null, null, null, cible, DEBUT.plusSeconds(30), DEBUT.plusSeconds(90)))
                .elements())
        .extracting(EvenementAudit::action)
        .containsExactly(ActionAudit.UTILISATEUR_REACTIVE);
  }

  @Test
  void pagine_le_journal() {
    Long cible = cibleUnique();
    for (int i = 0; i < 3; i++) {
      enregistrer(ActionAudit.MISSION_ANNULEE, 9L, cible, DEBUT.plusSeconds(i));
    }
    FiltreAudit filtre = new FiltreAudit(null, null, CibleAudit.MISSION, cible, null, null);

    PageResultat<EvenementAudit> seconde = audit.rechercher(filtre, new PageRequete(1, 2));

    assertThat(seconde.total()).isEqualTo(3);
    assertThat(seconde.elements()).hasSize(1);
    assertThat(seconde.elements().getFirst().creeLe()).isEqualTo(DEBUT);
  }

  @Test
  void la_base_refuse_toute_modification_et_tout_effacement() {
    enregistrer(ActionAudit.ARTISAN_VERIFIE, 1L, cibleUnique(), DEBUT);

    assertThatThrownBy(() -> jdbcTemplate.update("UPDATE journal_audit SET detail = 'x'"))
        .isInstanceOf(DataAccessException.class)
        .hasMessageContaining("ajout seulement");
    assertThatThrownBy(() -> jdbcTemplate.update("DELETE FROM journal_audit"))
        .isInstanceOf(DataAccessException.class);
    assertThatThrownBy(() -> jdbcTemplate.execute("TRUNCATE journal_audit"))
        .isInstanceOf(DataAccessException.class);
  }

  /** Seule exception a l'ajout seulement (V15) : l'oubli de l'adresse IP apres conservation. */
  @Test
  void le_depot_spring_n_expose_que_l_insertion_et_l_oubli_des_adresses_ip() {
    assertThat(Arrays.stream(JournalAuditSpringData.class.getMethods()).map(Method::getName))
        .containsExactlyInAnyOrder("save", "oublierAdressesIp");
  }

  @Test
  void oublier_les_adresses_ip_ne_touche_que_l_ip_des_lignes_anciennes() {
    Long cible = cibleUnique();
    Instant ancien = Instant.parse("2020-01-01T00:00:00Z");
    audit.enregistrer(
        EvenementAudit.nouveau(
            new Acteur(1L, "203.0.113.9"),
            ActionAudit.UTILISATEUR_SUSPENDU,
            cible,
            "motif fourni",
            ancien));
    audit.enregistrer(
        EvenementAudit.nouveau(
            new Acteur(1L, "203.0.113.8"), ActionAudit.UTILISATEUR_REACTIVE, cible, null, DEBUT));

    int oubliees = audit.oublierAdressesIp(ancien.plusSeconds(1));

    assertThat(oubliees).isPositive();
    assertThat(parCible(CibleAudit.UTILISATEUR, cible).elements())
        .extracting(EvenementAudit::adresseIp, EvenementAudit::detail)
        .containsExactly(tuple("203.0.113.8", null), tuple(null, "motif fourni"));
  }

  @Test
  void la_base_refuse_d_effacer_l_ip_en_meme_temps_qu_autre_chose_ou_de_la_remplacer() {
    Long cible = cibleUnique();
    audit.enregistrer(
        EvenementAudit.nouveau(
            new Acteur(1L, "203.0.113.7"), ActionAudit.MISSION_ANNULEE, cible, null, DEBUT));
    String condition = " WHERE cible_id = " + cible;

    assertThatThrownBy(
            () ->
                jdbcTemplate.update(
                    "UPDATE journal_audit SET adresse_ip = NULL, detail = 'x'" + condition))
        .hasMessageContaining("ajout seulement");
    assertThatThrownBy(
            () ->
                jdbcTemplate.update("UPDATE journal_audit SET adresse_ip = '1.1.1.1'" + condition))
        .hasMessageContaining("ajout seulement");
  }

  private void enregistrer(ActionAudit action, Long acteur, Long cible, Instant date) {
    audit.enregistrer(EvenementAudit.nouveau(new Acteur(acteur, null), action, cible, null, date));
  }

  private PageResultat<EvenementAudit> parCible(CibleAudit nature, Long cible) {
    return chercher(new FiltreAudit(null, null, nature, cible, null, null));
  }

  private PageResultat<EvenementAudit> chercher(FiltreAudit filtre) {
    return audit.rechercher(filtre, PAGE);
  }

  /** Chaque test vise sa propre cible : le journal ne peut pas etre vide entre deux tests. */
  private static Long cibleUnique() {
    return System.nanoTime();
  }
}
