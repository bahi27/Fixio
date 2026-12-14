# Mise en production de Fixio

Écrit pour la personne qui installe Fixio sur un serveur. L'application est une
API Java qui écoute en HTTP sur le port 8080, derrière un reverse proxy qui
termine HTTPS et sert aussi les fichiers du site. **Elle ne doit jamais être joignable directement depuis Internet.**

## Variables d'environnement

Toutes sont obligatoires, avec le profil `prod` comme sans profil. S'il en manque
une, l'application s'arrête tout de suite et la nomme. Elles n'ont aucune valeur
par défaut et ne doivent jamais être écrites dans le dépôt.

| Variable | Contenu | Exemple |
| --- | --- | --- |
| `DATABASE_URL` | adresse JDBC de PostgreSQL 17 | `jdbc:postgresql://10.0.0.5:5432/fixio` |
| `DATABASE_USERNAME` | compte de la base, propre à Fixio | `fixio` |
| `DATABASE_PASSWORD` | mot de passe de ce compte | long et aléatoire |
| `BAHI27_ORIGINES_AUTORISEES` | origines du site, séparées par des virgules ; `https://` obligatoire, joker `*` refusé | `https://exemple.fr` |
| `BAHI27_ADMIN_EMAIL` | email du premier administrateur | |
| `BAHI27_ADMIN_MOT_DE_PASSE` | son mot de passe, 12 caractères au moins | long et aléatoire |
| `BAHI27_STOCKAGE_DOSSIER` | dossier des photos, sur un disque persistant et sauvegardé | `/var/lib/fixio/pieces-jointes` |
| `BAHI27_SMTP_HOTE` | serveur SMTP d'envoi (STARTTLS exigé), obligatoire en mode `smtp` | `smtp.fournisseur.fr` |
| `BAHI27_COURRIEL_EXPEDITEUR` | adresse d'expédition des e-mails, obligatoire en mode `smtp` | `ne-pas-repondre@exemple.fr` |

Variables facultatives :

| Variable | Contenu | Par défaut |
| --- | --- | --- |
| `BAHI27_ANNUAIRE_ACTIF` | contrôle du SIRET dans l'Annuaire des entreprises (`recherche-entreprises.api.gouv.fr`, délai 3 s). `false` : aucun appel, le résultat est « non contrôlé » | `true` |
| `BAHI27_COURRIEL_MODE` | `smtp` (envoi réel), `inactif` (aucun e-mail : confirmation et mot de passe oublié inutilisables). `journal` est refusé hors du profil `dev` : il écrirait les liens dans les journaux | `smtp` |
| `BAHI27_SMTP_PORT` | port SMTP (STARTTLS) | `587` |
| `BAHI27_SMTP_UTILISATEUR` / `BAHI27_SMTP_MOT_DE_PASSE` | identifiants SMTP (secrets : coffre, jamais dans le dépôt) | aucun |
| `BAHI27_AUDIT_CONSERVATION_IP` | durée de conservation des adresses IP du journal d'audit, puis oubli automatique chaque jour | `90d` |
| `BAHI27_PAIEMENT_MODE` | `inactif` (aucun paiement en ligne) ou `stripe` ; `simulation` est refusé hors du profil `dev`. En `stripe`, `BAHI27_STRIPE_CLE_SECRETE` et `BAHI27_STRIPE_SECRET_WEBHOOK` deviennent obligatoires ; une clé live exige `BAHI27_STRIPE_LIVE=true`. Voir `docs/paiement.md` | `inactif` |

Les e-mails partent en tâche de fond : une panne SMTP n'échoue jamais une action,
elle est journalisée sans l'adresse ni le lien. Les liens pointent vers la première
origine de `BAHI27_ORIGINES_AUTORISEES`.

Le serveur doit pouvoir joindre `https://recherche-entreprises.api.gouv.fr` en
sortie. En cas de panne de ce service, l'inscription d'un artisan continue : le
résultat « non contrôlé » est affiché à l'administrateur.

Le compte ADMIN est créé au premier démarrage s'il n'existe pas. Changer la
variable ensuite ne change pas le mot de passe d'un compte existant.

## Ordre de démarrage

1. PostgreSQL 17 : base vide et compte dédié, non exposés sur Internet.
2. Dossier des photos : créé, accessible en écriture au seul compte système de
   l'application. Les documents de vérification des artisans (Kbis, attestations)
   vont dans son sous-dossier `documents-verification` : il ne doit **jamais** être
   servi par le proxy. Seul l'administrateur les lit, par l'API ; ils sont supprimés
   7 jours après sa décision.
3. Application : `mvn clean verify`, puis
   `java -jar app/target/app-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod`.
   Les migrations de la base s'appliquent toutes seules.
4. Contrôle : `curl http://localhost:8080/actuator/health` répond `{"status":"UP"}`.
5. Site : `cd front && npm ci && npm run build` (Node.js 24), puis copier le contenu de
   `front/dist` dans le dossier servi par le proxy. Node.js n'est pas nécessaire sur
   le serveur.
6. Reverse proxy en dernier, une fois l'application en bonne santé.

## Ce que le reverse proxy doit faire

`docs/Caddyfile.exemple` est une configuration Caddy 2 complète. Elle a été essayée
avec le profil `prod` et un certificat local : le parcours complet passe. Avec un
autre proxy, reproduire ces points :

- Servir HTTPS seulement et rediriger HTTP vers HTTPS.
- Servir le site et `/api` sous la **même origine**.
- Transmettre `X-Forwarded-For` et `X-Forwarded-Proto`. L'application ne les croit
  que s'ils viennent d'une adresse privée ou locale. Sans eux, ni HSTS ni la
  limitation par adresse IP ne fonctionnent correctement.
- Transmettre `/api/*` seulement. `/actuator` ne doit pas sortir.
- Pour toute autre adresse, servir le fichier de `front/dist` s'il existe, sinon
  `index.html` : les pages comme `/demandes/12` sont affichées par le site. Un fichier
  absent de `/assets/` doit répondre 404.
- Poser sur les fichiers du site les en-têtes de sécurité de l'exemple, surtout
  `Content-Security-Policy`. Le serveur ne les pose que sur ses propres réponses.
- `Cache-Control: no-cache` pour `index.html`, un an pour `/assets/*`, dont les noms
  changent à chaque version.
- Limiter la taille des envois à 6 Mo.

## À faire à la main

- [ ] Hébergement : serveur, pare-feu (80 et 443 seulement), mises à jour système.
- [ ] Nom de domaine et DNS.
- [ ] Certificat TLS et son renouvellement automatique.
- [ ] Reverse proxy, selon la section précédente.
- [ ] Sauvegardes quotidiennes de la base (`pg_dump`) **et** du dossier des photos,
      copiées hors du serveur. Les sauvegardes contiennent les documents des
      artisans : les chiffrer et limiter leur durée de conservation.
- [ ] Compte SMTP (fournisseur d'e-mails transactionnels), domaine d'expédition
      authentifié (SPF, DKIM, DMARC), puis `BAHI27_SMTP_*` et `BAHI27_COURRIEL_EXPEDITEUR`.
- [ ] Faire valider par un juriste les pages CGU, confidentialité et mentions légales
      (textes MODÈLES dans `front/src/textesLegaux.ts`) et compléter les passages entre
      crochets ; confirmer la durée de conservation des adresses IP (90 jours par défaut).
- [ ] Restauration testée pour de vrai sur une autre machine : une sauvegarde jamais
      restaurée ne compte pas.
- [ ] Mise à jour : sauvegarder, remplacer le jar et `front/dist` ensemble, contrôler la santé.
- [ ] Surveillance de `/actuator/health` et de l'espace disque.
- [ ] Coffre pour les variables secrètes.
- [ ] Paiement en ligne : compte Stripe, webhook, recette en mode test, versement aux
      artisans, validation juridique et fiscale, puis mode live, dans l'ordre de
      `docs/paiement.md`.

## Limites connues

- **Une seule instance.** Les compteurs de la limitation de débit sont en mémoire :
  ils repartent de zéro au redémarrage et ne sont pas partagés.
