# Règles de travail permanentes

## Lecture et économie
- Lis seulement : AGENTS.md, PLAN.md, le fichier de la phase (docs/phase-N.md),
  et docs/partie-1.puml quand une tâche en dépend. Jamais tout le dépôt.
- Ne lis jamais target/, .env, ni les sorties complètes de build.
- Pendant une tâche, build seulement les modules touchés
  (mvn -q -pl <module> -am verify). Build complet (mvn -q clean verify)
  avant chaque fusion dans la branche de phase et en fin de phase.
- Montre seulement la fin des sorties (BUILD SUCCESS/FAILURE, tests, première
  erreur). Pas de message d'attente. Pas de sous-agent sans nécessité.

## Git
- Branche de phase depuis main. Une branche feature/<domaine>-<sujet> par
  tâche, depuis la branche de phase, fusionnée en --no-ff quand c'est vert.
- Plusieurs petits commits par tâche, chacun vert pour son module.
  Format : <préfixe>(<domaine>): <description en français>
  (feat, fix, test, refactor, docs, chore).
- La case de PLAN.md est cochée dans le commit qui termine la tâche.
- Jamais de push, ni de git commit --amend, reset, rebase ou squash : une erreur
  se corrige par un nouveau commit. Jamais de commit sur main ni de tag : c'est le
  propriétaire qui fusionne et tague.

## Code
- Une fonction fait 20 lignes maximum. Exceptions, et rien d'autre : la
  documentation Swagger et les constructeurs d'entités.

## Honnêteté et écarts
- Ne t'écarte jamais d'une consigne sans demander AVANT. Un arrêt exigé = tu
  attends réellement la réponse.
- Ne dis jamais "terminé" sans avoir lancé la commande et montré sa fin.
  Ne devine jamais un artefact ou une version : vérifie ou dis "je ne sais pas".
- Aucune nouvelle dépendance sans proposition (module, licence, raison).
  Licences : Apache 2.0, MIT, BSD, EPL, LGPL en librairie. Jamais AGPL.
- Ne désactive jamais un test, n'abaisse jamais un seuil, ne contourne jamais
  ArchUnit. Aucun secret dans le dépôt, les logs ou les messages.

## Tests
- Un test ne force jamais une configuration (profil, drapeau, variable) que le
  lancement réel n'utilise pas : un test SANS profil (défaut production) et un
  avec le profil dev quand c'est pertinent.
- Chaque endpoint : cas normaux et d'erreur, plus sans jeton (401), mauvais rôle
  (403), ressource d'autrui (404), jeton expiré, jeton révoqué, compte désactivé.
- Tests de non-fuite sur le contenu brut des réponses.
- Pagination : défaut 20, maximum 50 (au-delà : 400). Aucune route publique
  nouvelle sans mon accord. Migrations : ne modifie jamais une migration appliquée.
## Ports autorisés (interfaces dans `domain`)
- Une interface Repository par entité métier.
- PasswordHasher et JetonService (module `security`), FileStorage (module `storage`).
- Transaction : enveloppe un cas d'usage entier (lectures comprises) ; une
  transaction imbriquée rejoint la première. Implémentée dans `persistence`.
- Les exceptions techniques (Spring, JPA) sont traduites dans l'adaptateur en
  exceptions du domaine (ex : ConflitDeConcurrenceException, 409 côté web).
- LimiteurDebit (implémenté en mémoire dans `web`, une seule instance).
- Toute autre interface demande mon accord.

## Accès et erreurs
- Ressource absente ou d'un autre utilisateur : RessourceIntrouvableException
  (404), même message dans les deux cas. Référence invalide dans le corps d'une
  requête : RegleMetierException (400). Bon rôle mais condition manquante (profil
  artisan non vérifié) : AccesInterditException (403). Conflit de version : 409.
  Seule exception validée : l'adresse d'intervention citée dans le corps d'une
  demande reste 404 (absente et d'autrui indiscernables).
- Coordonnées (téléphone, prénom, adresse complète) : seulement dans le détail
  d'une mission PLANIFIEE ou EN_COURS, pour ses deux participants. Jamais dans une
  liste, jamais l'email, le SIRET ni le nom légal.
- `mission` dépend de `request` par ses services, jamais l'inverse (ArchUnit).
- Un DTO vu par un autre rôle que le propriétaire a un test qui verrouille la liste
  exacte de ses champs, plus un test de non-fuite sur le contenu brut.
- Fichiers envoyés : type reconnu par le contenu, jamais par l'extension ; nom
  d'origine nettoyé pour l'affichage seulement ; téléchargement en pièce jointe
  avec nosniff.
- Un cas d'usage qui écrit plusieurs lignes passe par le port Transaction.
