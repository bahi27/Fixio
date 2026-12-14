# Phase 10 : confiance et échanges

Trois briques : les avis sur l'artisan, une messagerie par mission, et les notifications
(dans l'interface et par email), avec des préférences simples.

## Tâches

1. **Avis (domaine, base, application).**
   - Après une mission TERMINEE, son client note l'artisan : une note de 1 à 5 et un
     commentaire facultatif de 500 caractères au plus.
   - Un seul avis par mission, garanti par une contrainte unique en base (V16).
   - À chaque dépôt ou masquage, la moyenne et le nombre d'avis visibles du profil
     artisan sont recalculés.
2. **Avis (web).**
   - Le client dépose son avis et le relit : `/api/clients/moi/missions/{id}/avis`.
   - L'artisan lit ses avis : `/api/artisans/moi/avis`.
   - L'administrateur liste et masque les avis : `/api/admin/avis`,
     `/api/admin/avis/{id}/masquer`.
   - Le nombre d'avis s'ajoute à la moyenne déjà présente dans les offres reçues par le
     client.
3. **Messagerie (domaine, base, application).**
   - Messages en texte seul, de 1 000 caractères au plus (V17).
   - Écriture pendant PLANIFIEE et EN_COURS. Lecture par les deux participants, à tout
     moment.
   - Signalement d'un message de l'autre participant. Masquage ou classement par
     l'administrateur.
4. **Messagerie (web).**
   - `/api/clients/moi/missions/{id}/messages` et
     `/api/artisans/moi/missions/{id}/messages` (GET et POST), plus
     `…/messages/{messageId}/signalement`.
   - Administration : `/api/admin/messages/signales`, `…/{id}/masquer`, `…/{id}/classer`.
   - Limitation de débit : 30 messages par heure et par compte.
5. **Notifications.**
   - Notification en base (V18) pour chaque événement :
     - nouvelle offre ;
     - offre acceptée ;
     - nouveau message ;
     - mission planifiée, démarrée, terminée ou annulée (pour l'autre participant) ;
     - nouvel avis.
   - Email selon les préférences du compte, en trois catégories : offres, messages,
     missions et avis.
   - Routes `/api/utilisateurs/moi/notifications` : liste, nombre de non lues, marquer lue,
     tout marquer lu. Routes `/api/utilisateurs/moi/preferences-notification` : GET et PUT.
6. **RGPD.**
   - L'export inclut les avis, les messages écrits et les préférences.
   - La suppression du compte :
     - efface les notifications et les préférences ;
     - remplace le texte des messages écrits ;
     - retire le commentaire des avis donnés, en gardant la note.
7. **Site.**
   - Étoiles et nombre d'avis sur les offres.
   - Formulaire d'avis sur une mission terminée ; avis sur le profil artisan.
   - Messagerie dans le détail d'une mission, avec un bouton de signalement.
   - Cloche avec pastille et page des notifications ; préférences dans « Mon compte ».
   - Pages d'administration des avis et des messages signalés.
   - Vitest, Playwright, axe ; fin de phase.

## Décisions (option la plus simple et la plus sûre)

- **Pas de coordonnées dans les messages.** Une mission n'existe qu'après l'acceptation :
  aucun échange n'est donc possible avant. Pour rester sûr, tout message qui contient une
  adresse email ou un numéro de téléphone est refusé (400), **quel que soit le statut**.
  - Les coordonnées restent ainsi dans le seul détail d'une mission PLANIFIEE ou EN_COURS,
    comme l'exige AGENTS.md.
  - L'historique d'une mission terminée n'en contient jamais.
  - La détection est volontairement large : suite de 9 chiffres ou plus, séparateurs
    compris, et forme `x@y.z`.
- **Statuts.** On écrit pendant PLANIFIEE et EN_COURS ; ensuite, la conversation se lit
  seulement.
- **Messages vus par l'autre participant.** Le DTO ne porte ni nom ni identifiant
  d'utilisateur : seulement `deMoi`, le texte (absent si masqué), la date, `masque` et
  `signaleParMoi`. Sa liste de champs est verrouillée par un test.
- **Avis.**
  - Un avis masqué disparaît de la moyenne et des listes.
  - Le texte de l'avis n'apparaît pas sur les offres, seulement la moyenne arrondie à une
    décimale et le nombre d'avis.
  - Le masquage n'a pas de motif (action réversible par la base, journalisée
    `AVIS_MASQUE`).
- **Note moyenne sur les offres.** Le profil artisan porte déjà `noteMoyenne` et
  `nombreAvis` (à 0 depuis la phase 2), lus par les offres reçues et la recherche. Le
  service des avis les recalcule depuis les avis visibles, dans la même transaction, à
  chaque dépôt ou masquage. Aucune requête de plus à l'affichage. `nombreAvis` s'ajoute au
  DTO des offres reçues, dont la liste de champs est verrouillée par un test.
- **Notifications.**
  - Une notification ne stocke que son type, l'identifiant de sa cible et ses dates :
    aucun texte, aucune donnée personnelle. Le site compose le libellé et le lien.
  - Un nouveau message n'envoie un email que si le destinataire n'a pas déjà une
    notification de message non lue pour cette mission : pas de rafale.
  - Les préférences valent « tout activé » tant que le compte ne les a pas changées.
  - L'email exige toujours une adresse confirmée et un compte actif.
- **Routes de notification** sous `/api/utilisateurs/moi/…`, réservées aux rôles CLIENT et
  ARTISAN (l'administrateur n'en reçoit pas).
- **Signalement.**
  - Il est idempotent.
  - On ne signale pas son propre message (400).
  - Un message classé peut être signalé de nouveau seulement s'il n'a pas déjà été classé :
    l'administrateur ne le revoit pas en boucle.
- **Rafraîchissement de la pastille.** Le nombre de notifications non lues se relit toutes
  les 60 secondes et au retour sur l'onglet. C'est bien en dessous de la limite de
  120 requêtes par minute.

## Critères de fin

- Chaque endpoint a ses cas normaux et d'erreur, le 403 (mauvais rôle) et le 404 (ressource
  d'autrui). Les cas 401, jeton expiré, jeton révoqué et compte désactivé sont couverts par
  les tests qui découvrent toutes les routes.
- Le DTO des messages et celui des offres reçues (avec la note) ont un test de liste
  exacte des champs et un test de non-fuite sur le contenu brut.
- Build complet vert (JaCoCo 80/70, ArchUnit, Spotless). Lint, typecheck, Vitest,
  Playwright avec axe : verts.
- Lancement réel en `dev` : message, notification et email visibles dans les logs.
- PLAN.md, README, rapport `docs/rapports/phase-10.md`.
