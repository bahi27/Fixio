# Configuration

Toute la configuration passe par des variables d'environnement. Ce document est la liste
de référence pour la production. Le profil `dev` (celui de `./run.sh`) a ses propres
valeurs par défaut, plus bas.

Les secrets (mots de passe, clés, `whsec_…`) vont dans `prod.env` ou le coffre de
l'hébergeur, jamais dans le dépôt ni dans un message.

## Obligatoires

Avec le profil `prod` comme sans profil. S'il en manque une, l'application s'arrête et la
nomme. Le compose d'exemple les remplit à partir de `prod.env`.

| Variable | Contenu | Exemple |
| --- | --- | --- |
| `DATABASE_URL` | adresse JDBC de PostgreSQL 17 | `jdbc:postgresql://postgres:5432/bahi27` |
| `DATABASE_USERNAME` | compte de la base, propre à Coup de Pro | `bahi27` |
| `DATABASE_PASSWORD` | mot de passe de ce compte | long et aléatoire |
| `BAHI27_ORIGINES_AUTORISEES` | origines du site, séparées par des virgules ; `https://` obligatoire, joker `*` refusé | `https://exemple.fr` |
| `BAHI27_ADMIN_EMAIL` | e-mail du premier administrateur | |
| `BAHI27_ADMIN_MOT_DE_PASSE` | son mot de passe, 12 caractères au moins | long et aléatoire |
| `BAHI27_STOCKAGE_DOSSIER` | dossier des fichiers, sur un volume persistant et sauvegardé (fixé par l'image Docker) | `/var/lib/bahi27/pieces-jointes` |
| `BAHI27_SMTP_HOTE` | serveur SMTP (STARTTLS exigé), obligatoire en mode `smtp` | `smtp.fournisseur.fr` |
| `BAHI27_COURRIEL_EXPEDITEUR` | adresse d'expédition, obligatoire en mode `smtp` | `ne-pas-repondre@exemple.fr` |

## Facultatives

| Variable | Contenu | Par défaut |
| --- | --- | --- |
| `BAHI27_ANNUAIRE_ACTIF` | contrôle du SIRET dans l'Annuaire des entreprises (`recherche-entreprises.api.gouv.fr`, délai 3 s). `false` : aucun appel, résultat « non contrôlé » | `true` |
| `BAHI27_COURRIEL_MODE` | `smtp` ou `inactif` (aucun e-mail : confirmation et mot de passe oublié inutilisables). `journal` est refusé hors `dev` | `smtp` |
| `BAHI27_SMTP_PORT` | port SMTP (STARTTLS) | `587` |
| `BAHI27_SMTP_UTILISATEUR` / `BAHI27_SMTP_MOT_DE_PASSE` | identifiants SMTP (secrets) | aucun |
| `BAHI27_AUDIT_CONSERVATION_IP` | conservation des adresses IP du journal d'audit, puis oubli automatique | `90d` |
| `BAHI27_DEMANDES_EXPIRATION` | une demande publiée sans changement depuis cette durée (ou dont la date souhaitée est passée) est annulée, et ses offres en attente refusées | `60d` |
| `BAHI27_PAIEMENT_MODE` | `inactif` ou `stripe` (`simulation` refusé hors `dev`). Voir « Paiement » | `inactif` |
| `BAHI27_ANTIVIRUS_MODE` | `clamav` (chaque photo et chaque document est analysé avant d'être stocké : infecté → 400, clamd injoignable → 503) ou `inactif`. Toute autre valeur est refusée au démarrage | `inactif` (le compose d'exemple met `clamav`) |
| `BAHI27_CLAMAV_HOTE` / `BAHI27_CLAMAV_PORT` | adresse de clamd, hôte obligatoire en mode `clamav` | aucun / `3310` |
| `LOGGING_STRUCTURED_FORMAT_CONSOLE` | `ecs` : journaux en JSON (Elastic Common Schema) ; vide : texte | vide (le compose d'exemple met `ecs`) |

- Les e-mails partent en tâche de fond : une panne SMTP n'échoue jamais une action. Elle
  est journalisée sans l'adresse ni le lien. Les liens pointent vers la première
  origine de `BAHI27_ORIGINES_AUTORISEES`.
- Le serveur doit pouvoir joindre `https://recherche-entreprises.api.gouv.fr` et, en mode
  `stripe`, `https://api.stripe.com` en sortie.

## Paiement et versement aux artisans

Lues seulement si `BAHI27_PAIEMENT_MODE=stripe`, sauf la commission. Mode d'emploi :
`docs/paiement.md`.

| Variable | Contenu | Par défaut |
| --- | --- | --- |
| `BAHI27_STRIPE_CLE_SECRETE` | clé secrète de l'API (`sk_…`, ou mieux une clé restreinte `rk_…`). **Secret, obligatoire en mode `stripe`** | aucun |
| `BAHI27_STRIPE_SECRET_WEBHOOK` | secret de signature du webhook « Votre compte » (`whsec_…`). **Secret, obligatoire en mode `stripe`** | aucun |
| `BAHI27_STRIPE_SECRET_WEBHOOK_CONNECT` | secret de signature du webhook « Comptes connectés ». **Secret.** Facultatif pour le démarrage, à poser dès que des artisans sont payés | aucun |
| `BAHI27_STRIPE_LIVE` | `true` pour accepter une clé live ; sinon une clé live empêche le démarrage | `false` |
| `BAHI27_STRIPE_API` | adresse de l'API, à ne changer que pour des tests | `https://api.stripe.com` |
| `BAHI27_COMMISSION_POURCENTAGE` | part gardée par la plateforme, entier de 0 à 99. Ne change pas les versements déjà prévus | `10` |

**Adresses de retour** après l'inscription d'un artisan chez Stripe : pas de variable.
Elles sont construites sur la **première** origine de `BAHI27_ORIGINES_AUTORISEES` :
`<site>/artisan/versements?retour=1` et `?rafraichir=1`. L'adresse publique du site doit
donc être la première de la liste.

## Développement

Valeurs du profil `dev` quand la variable est absente. `.env` (copie de `.env.example`) les remplace.

| Variable | Par défaut | Effet |
| --- | --- | --- |
| `DATABASE_HOST`, `DATABASE_PORT`, `DATABASE_NAME` | `localhost`, `5432`, `bahi27` | remplacent `DATABASE_URL` |
| `DATABASE_USERNAME`, `DATABASE_PASSWORD` | `bahi27` | compte de la base locale |
| `BAHI27_ORIGINES_AUTORISEES` | `http://localhost:5173,http://localhost:8080` | site et Swagger |
| `BAHI27_ADMIN_EMAIL`, `BAHI27_ADMIN_MOT_DE_PASSE` | vides | aucun administrateur créé |
| `BAHI27_STOCKAGE_DOSSIER` | `donnees/pieces-jointes` | ignoré par Git |
| `BAHI27_COURRIEL_MODE` | `journal` | les e-mails s'affichent dans le terminal du serveur |
| `BAHI27_PAIEMENT_MODE` | `inactif` | comme en production : le client paie l'artisan directement. `simulation` rejoue le paiement en ligne sans Stripe |
| `BAHI27_API` | `http://localhost:8080` | site seulement : adresse du serveur pour `npm run dev` |
| `CAPTURES`, `CAPTURES_SITE`, `ECRANS`, `CAPTURES_LARGEURS` | `apres`, `http://localhost:5173`, tous, `390,768,1280` | `npm run captures` : sous-dossier, adresse du site, filtre sur le nom des écrans, largeurs en pixels séparées par des virgules |

## Déploiement avec Docker Compose

Lues par `deploiement/`, pas par l'application. `DATABASE_URL` et `BAHI27_ORIGINES_AUTORISEES` en sont
déduites.

| Variable | Contenu |
| --- | --- |
| `BAHI27_DOMAINE` | domaine du site, obligatoire |
| `BAHI27_EMAIL_ACME` | adresse donnée à Let's Encrypt pour le certificat, obligatoire |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | base, compte et mot de passe créés au premier démarrage |
| `BAHI27_FICHIERS`, `BAHI27_SAUVEGARDE_JOURS` | sauvegarde : dossier des fichiers, jours gardés |
| `BAHI27_RESTAURATION_CONFIRMEE` | `oui` pour autoriser une restauration, qui remplace les données |

## Limites

Réglables dans `application.yml` (`bahi27.limites.*`), comptées en mémoire par instance. Un dépassement
répond 429 avec l'en-tête `Retry-After`, en secondes.

| Règle | Valeur |
| --- | --- |
| Connexion | 5 essais par minute et par adresse IP |
| Inscription | 5 par heure et par adresse IP |
| Demandes d'e-mail (mot de passe oublié, confirmation) | 5 par heure et par adresse IP |
| Messages de mission | 30 par heure et par compte |
| Reste de l'API | 120 requêtes par minute et par utilisateur |

D'autres limites sont des règles du métier, écrites dans le code : 20 demandes ouvertes par client,
50 offres en attente par artisan, 5 photos par demande (5 Mo et 25 millions de pixels chacune).
