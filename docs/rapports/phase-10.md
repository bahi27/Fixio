# Rapport de la phase 10 : confiance et échanges

Branche `phase-10` (depuis `phase-9`). Le travail est sur une seule branche de tâche,
`feature/mission-confiance-echanges`, fusionnée en `--no-ff`.

## Fait

- **Avis.**
  - Après une mission TERMINEE, le client note l'artisan de 1 à 5, avec un commentaire
    de 500 caractères au plus. Un seul avis par mission (contrainte unique, migration V16).
  - L'artisan lit ses avis sans rien sur le client.
  - Les offres reçues montrent la moyenne (une décimale) et le nombre d'avis.
  - L'administrateur masque un avis : il sort de la moyenne ; l'action est journalisée
    (`AVIS_MASQUE`).
- **Messagerie par mission** (V17).
  - Texte seul, 1000 caractères, pendant PLANIFIEE et EN_COURS ; ensuite, lecture seule.
  - Tout e-mail ou numéro de 9 chiffres ou plus est refusé (400).
  - 30 messages par heure et par compte (429 avec `Retry-After`).
  - Signalement d'un message de l'autre participant ; l'administrateur le masque ou le
    classe sans suite (journalisé : `MESSAGE_MASQUE`, `SIGNALEMENT_CLASSE`).
  - Le DTO vu par l'autre participant n'a ni nom ni identifiant ; sa liste de champs est
    verrouillée par un test.
- **Notifications** (V18).
  - Dans le site : cloche avec pastille (relue chaque minute) et page des notifications.
  - Par e-mail : seulement vers une adresse confirmée et pour une catégorie acceptée
    (offres, messages, missions), choisie dans « Mon compte ». Un seul e-mail tant qu'un
    message de la mission reste non lu.
  - Événements : nouvelle offre, offre acceptée, nouveau message, mission planifiée,
    démarrée, terminée, annulée, nouvel avis.
  - Une panne d'envoi n'échoue jamais l'action.
- **RGPD.**
  - L'export contient les avis donnés et reçus, les messages écrits et les choix d'e-mails.
  - La suppression du compte :
    - efface les notifications et les préférences ;
    - remplace le texte des messages par « Message supprime » ;
    - retire le commentaire des avis en gardant la note.
- **Site.** Étoiles sur les offres, formulaire d'avis, avis reçus sur le profil artisan,
  conversation dans le détail de mission, cloche, choix des e-mails, pages
  d'administration « Avis » et « Messages signalés ».

## Vérifications

- Build complet `mvn -q clean verify` (JaCoCo 80/70, ArchUnit, Spotless) : EXIT=0.
- Module `app` : MessagerieIntegrationTest 7/7, NotificationsIntegrationTest 4/4,
  AvisIntegrationTest 5/5. Ils couvrent les cas suivants :
  - 401, 403, 404 (ressource d'autrui) et 400 (pagination à 51) ;
  - le débit ;
  - le journal d'audit ;
  - la non-fuite sur le contenu brut.

  Les cas « jeton expiré, révoqué, compte désactivé » de toutes les routes, nouvelles
  comprises, sont couverts par les tests qui découvrent les routes automatiquement.
- Front : lint et typecheck OK. Vitest : 106/106.
- Playwright avec axe : 43/43, dont 3 scénarios nouveaux, en local contre le jar en
  profil `dev` (lancement réel sur PostgreSQL 17, migrations V16 à V18 appliquées).

## Corrections faites pendant la phase

- La cloche avait un `aria-label` différent du texte visible (règle axe
  `label-content-name-mismatch`). Le nombre de non lues est maintenant un texte
  visuellement caché : « Notifications (2 non lues) ».
- Le champ du message s'appelait `contenu`, comme l'identifiant de la zone principale de
  la page : il s'appelle `message` côté formulaire.
- Le test E2E de recherche d'un compte lisait la liste avant le filtre. Sur une base E2E
  réutilisée, plusieurs comptes « d*** » apparaissaient : le test attend maintenant
  exactement un résultat.

## Écarts

- **Une seule branche de tâche** au lieu d'une par tâche : avis, messagerie et
  notifications modifient les mêmes services de mission et la même configuration. Noté
  dans le journal des décisions.
- **Coordonnées refusées pendant toute la mission**, pas seulement « avant acceptation »
  comme le dit la consigne. Une mission n'existe qu'après l'acceptation : la règle
  littérale serait vide. C'est l'option la plus sûre.
- **Pas de page publique d'un artisan avec ses avis** : ce serait une route publique
  nouvelle, interdite sans accord. Les avis sont visibles par l'artisan (son profil) et,
  en moyenne, par le client sur les offres.
- **Interface de messagerie** : elle montre les 20 derniers messages, relus chaque minute,
  sans temps réel (WebSocket) ni historique paginé dans le site. L'API pagine déjà.
- Pas de nouvelle capture d'écran pour cette phase (non demandée).

## Paquets ajoutés

Aucun.
