package fr.bahi27.persistence.user;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.user.FiltreUtilisateurs;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.persistence.PersistenceTestConfiguration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(classes = PersistenceTestConfiguration.class)
@Testcontainers
class RechercheUtilisateurJpaTest {

  private static final Instant DEBUT = Instant.parse("2026-12-01T08:00:00Z");

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private UtilisateurRepositoryJpa repository;
  @Autowired private JdbcTemplate jdbcTemplate;

  @BeforeEach
  void preparer() {
    jdbcTemplate.update("DELETE FROM adresse");
    jdbcTemplate.update("DELETE FROM utilisateur");
    creer("ancien@exemple.fr", Role.CLIENT, StatutUtilisateur.ACTIF, 0);
    creer("artisan@exemple.fr", Role.ARTISAN, StatutUtilisateur.SUSPENDU, 60);
    creer("recent@exemple.fr", Role.CLIENT, StatutUtilisateur.SUSPENDU, 120);
  }

  @Test
  void sans_filtre_les_plus_recents_d_abord_et_pagine() {
    PageResultat<Utilisateur> premiere = chercher(new FiltreUtilisateurs(null, null, null), 0, 2);

    assertThat(premiere.total()).isEqualTo(3);
    assertThat(premiere.elements())
        .extracting(Utilisateur::getEmail)
        .containsExactly("recent@exemple.fr", "artisan@exemple.fr");
    assertThat(chercher(new FiltreUtilisateurs(null, null, null), 1, 2).elements())
        .extracting(Utilisateur::getEmail)
        .containsExactly("ancien@exemple.fr");
  }

  @Test
  void filtre_par_role_statut_et_email_complet() {
    assertThat(
            chercher(new FiltreUtilisateurs(Role.CLIENT, StatutUtilisateur.SUSPENDU, null), 0, 20)
                .elements())
        .extracting(Utilisateur::getEmail)
        .containsExactly("recent@exemple.fr");
    assertThat(chercher(new FiltreUtilisateurs(null, null, "Artisan@Exemple.fr"), 0, 20).total())
        .isEqualTo(1);
    assertThat(chercher(new FiltreUtilisateurs(null, null, "artisan@exemple"), 0, 20).total())
        .isZero();
  }

  private PageResultat<Utilisateur> chercher(FiltreUtilisateurs filtre, int page, int taille) {
    return repository.rechercher(filtre, new PageRequete(page, taille));
  }

  private void creer(String email, Role role, StatutUtilisateur statut, int secondes) {
    Instant date = DEBUT.plusSeconds(secondes);
    repository.sauvegarder(
        new Utilisateur(null, email, "hash", "Nom", "Prenom", null, role, statut, date, date));
  }
}
