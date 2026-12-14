# Rapport de la phase 8 : comptes et RGPD

Branche `phase-8` (depuis `main` au tag `phase-7-terminee`). Le travail est sur
`feature/user-courriel`, fusionné en `--no-ff`.

## Fait

- **Courriel.**
  - Port `Courriel` dans `domain`.
  - Trois adaptateurs dans `app/courriel` :
    - SMTP, configuré par variables d'environnement, STARTTLS exigé, envoi en tâche de fond ;
    - journal, pour le profil `dev` seulement ;
    - inactif.
  - Un faux adaptateur sert aux tests.
- **Jetons de courriel.** Ils sont hachés en base (V14) et à usage unique. Le jeton est placé
  dans le fragment `#jeton=` du lien : il n'est donc jamais envoyé au serveur avec l'adresse
  de la page.
- **Confirmation d'adresse.** Elle est envoyée à l'inscription, avec un renvoi possible
  depuis « Mon compte ».
- **Mot de passe oublié.** Le lien vaut 1 heure. La réponse est la même (202) que l'adresse
  existe ou non. Une réinitialisation réussie confirme l'adresse et lève le verrouillage.
- **Notifications par email.**
  - Le client est prévenu d'une nouvelle offre.
  - L'artisan est prévenu de l'acceptation de son offre.
  - L'envoi a lieu après la transaction, et seulement vers des comptes actifs dont l'adresse
    est confirmée.
- **Limitation de débit.** Les quatre routes de courriel partagent un compteur : 5 par heure
  et par IP.
- **RGPD.**
  - Export JSON (`/api/utilisateurs/moi/export`, en pièce jointe, `no-store`).
  - Suppression du compte avec mot de passe. Elle est refusée tant qu'une mission est
    planifiée ou en cours. Elle anonymise le compte, le profil artisan, les demandes, les
    offres, les adresses et la rue des missions.
  - Pages CGU, confidentialité et mentions légales, avec des textes modèles marqués « à faire
    valider par un juriste ».
- **Journal d'audit.**
  - Les motifs libres sont journalisés sous la forme « motif fourni ».
  - Les adresses IP sont effacées après la durée de conservation (`BAHI27_AUDIT_CONSERVATION_IP`,
    90 jours par défaut), par une purge planifiée.
  - Le déclencheur V15 n'autorise que cette modification.
- **Site.** Pages mot de passe oublié, réinitialisation, confirmation, mon compte et pages
  légales, avec un pied de page.

## Vérifications

- `mvn -q clean verify` (JaCoCo 80/70, ArchUnit, Spotless) : EXIT=0.
- Front : lint OK, typecheck OK, Vitest 100/100. Playwright avec axe : 40 passés, en local
  contre le jar en profil `dev` et PostgreSQL 17.
- Lancement réel en `dev` :
  - le démarrage applique V14 et V15 ;
  - « mot de passe oublié » répond 202 pour une adresse connue comme pour une adresse
    inconnue ;
  - le lien apparaît dans les logs pour l'adresse connue seulement.
- Parité CI : la CI lance le jar en profil `dev`, donc en mode journal. Les tests Maven
  reçoivent les variables SMTP de test par le `pom` de `app`. Aucun changement de workflow
  n'est nécessaire.

## Écarts et décisions

- Une seule branche de tâche pour les tâches 1 à 8, qui partagent les mêmes services
  (détail dans `docs/phase-8.md`).
- Nouveau port `Courriel`, demandé par la consigne de phase.
- **Nouvelle dépendance `spring-boot-starter-mail` 4.1.1** (module `app`) :
  - elle apporte `jakarta.mail-api` 2.1.5 et `angus-mail` 2.0.5 ;
  - leur licence est EPL-2.0, GPL-2.0 avec Classpath Exception ou EDL, utilisée sous EPL-2.0 ;
  - elle sert à l'envoi SMTP.
- Le correctif `fix(mission)` enregistre désormais la rue anonymisée d'une mission.
  `copierDepuis` l'ignorait jusqu'ici.

## Reste et risques

- À faire par l'humain :
  - fournir un SMTP réel avec SPF/DKIM ;
  - faire valider les trois textes légaux par un juriste ;
  - choisir la durée de conservation des IP.
- Les fichiers d'un compte supprimé sont effacés après la transaction. Si cet effacement
  échoue, le fichier reste orphelin ; son nettoyage est prévu en phase 12.
- La file d'envoi SMTP est en mémoire : un redémarrage perd les emails en attente.
