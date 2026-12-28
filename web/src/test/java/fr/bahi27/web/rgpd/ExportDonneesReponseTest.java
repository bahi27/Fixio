package fr.bahi27.web.rgpd;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.application.rgpd.DonneesPersonnelles;
import fr.bahi27.application.rgpd.EchangesPersonnels;
import fr.bahi27.domain.mission.AdresseIntervention;
import fr.bahi27.domain.mission.Mission;
import fr.bahi27.domain.mission.StatutMission;
import fr.bahi27.domain.notification.PreferencesNotification;
import fr.bahi27.domain.user.Adresse;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.StatutUtilisateur;
import fr.bahi27.domain.user.Utilisateur;
import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class ExportDonneesReponseTest {

  private static final Instant MAINTENANT = Instant.parse("2026-12-14T10:00:00Z");

  @Test
  void une_mission_exportee_ne_donne_jamais_la_rue_de_l_autre_partie() {
    assertThat(noms(ExportDonneesReponse.MissionExportee.class))
        .containsExactly(
            "id", "statut", "prixFinalCentimes", "codePostal", "ville", "datePlanifiee", "creeLe");
    assertThat(noms(ExportDonneesReponse.Compte.class)).doesNotContain("motDePasseHash", "id");
  }

  @Test
  void avis_et_messages_exportes_ne_nomment_jamais_l_autre_participant() {
    assertThat(noms(ExportDonneesReponse.AvisExporte.class))
        .containsExactly("id", "missionId", "note", "commentaire", "masque", "creeLe");
    assertThat(noms(ExportDonneesReponse.MessageExporte.class))
        .containsExactly("id", "missionId", "contenu", "creeLe");
  }

  @Test
  void le_json_contient_les_donnees_du_titulaire_sans_hash_ni_rue_de_mission() {
    Utilisateur compte =
        new Utilisateur(
            7L,
            "lea@exemple.fr",
            "hash-secret",
            "Martin",
            "Lea",
            "0600000000",
            Role.CLIENT,
            StatutUtilisateur.ACTIF,
            MAINTENANT,
            MAINTENANT);
    Adresse adresse =
        new Adresse(
            1L, 7L, "3 rue Mienne", "69001", "Lyon", "France", true, MAINTENANT, MAINTENANT);
    Mission mission =
        new Mission(
            2L,
            3L,
            100L,
            new AdresseIntervention("9 rue Autre", "69002", "Lyon", "France"),
            MAINTENANT,
            null,
            null,
            StatutMission.TERMINEE,
            MAINTENANT,
            MAINTENANT);

    String json =
        JsonMapper.builder()
            .build()
            .writeValueAsString(
                ExportDonneesReponse.depuis(
                    new DonneesPersonnelles(
                        compte,
                        "data:image/png;base64,AAAA",
                        List.of(adresse),
                        Optional.empty(),
                        List.of(),
                        List.of(),
                        List.of(mission),
                        new EchangesPersonnels.Export(
                            List.of(),
                            List.of(),
                            List.of(),
                            PreferencesNotification.parDefaut(compte.getId()))),
                    MAINTENANT));

    assertThat(json)
        .contains("lea@exemple.fr", "0600000000", "3 rue Mienne", "\"ville\":\"Lyon\"")
        .contains("\"profilArtisan\":null", "data:image/png;base64,AAAA")
        .doesNotContain("hash-secret", "9 rue Autre");
  }

  private static List<String> noms(Class<? extends Record> type) {
    return Arrays.stream(type.getRecordComponents()).map(RecordComponent::getName).toList();
  }
}
