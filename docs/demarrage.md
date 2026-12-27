# Démarrage

Lancer le projet en un quart d'heure, puis savoir où changer quoi. Les commandes se lancent depuis
la racine du dépôt.

## 1. Installer les outils

| Outil | Version | Vérifier |
| --- | --- | --- |
| JDK Eclipse Temurin | 21 | `java -version` |
| Maven | 3.9 ou plus | `mvn -version` |
| Node.js | 24 | `node -v` |
| Docker et Compose | récents | `docker compose version` |

## 2. Lancer

```bash
cp .env.example .env          # puis remplir BAHI27_ADMIN_EMAIL et BAHI27_ADMIN_MOT_DE_PASSE (12 caractères)
./run.sh                      # base PostgreSQL + serveur sur http://localhost:8080
```

Dans un second terminal :

```bash
cd front && npm ci && npm run dev    # site sur http://localhost:5173
```

`curl http://localhost:8080/actuator/health` répond `{"status":"UP"}`. Les e-mails ne partent pas :
leur contenu, liens compris, s'affiche dans le terminal du serveur.

## 3. Essayer un parcours

Deux navigateurs (ou une fenêtre privée) pour garder deux comptes ouverts.

1. Créer un compte client et un compte artisan.
2. Artisan : créer son profil (un vrai SIRET de 14 chiffres), un métier, un moyen de paiement.
3. Administrateur : Vérifications, approuver l'artisan.
4. Client : déposer une demande dans ce métier. Artisan : envoyer une offre. Client : l'accepter.
5. Artisan : fixer la date, commencer, terminer. Client : « J'ai payé », puis laisser un avis.

Le site ne gère pas l'argent : le client paie l'artisan directement (décision 014).

## 4. Tester

```bash
mvn clean verify                                  # tout le serveur (Docker doit tourner)
mvn -q -pl domain -am verify                      # un module et ceux dont il dépend
cd front && npm run lint && npm run typecheck && npm test
```

Avant de committer : `mvn spotless:apply` et `cd front && npm run format`. Les parcours dans un
navigateur (Playwright) sont expliqués dans `front/README.md`.

## 5. Où changer quoi

| Je veux changer… | Où |
| --- | --- |
| un texte du site | `front/src/textes/index.ts` ; l'accueil et la sécurité dans `fr.ts`, les pages légales dans `legaux.ts` |
| une couleur | `front/src/styles/tokens.css`, et nulle part ailleurs (décision 009) |
| un message d'erreur du serveur | l'exception levée dans `domain` ; sa traduction dans `front/src/textes/index.ts` (`serveur`) |
| la liste des métiers | une nouvelle migration (voir plus bas) ; ou `POST /api/admin/categories`, qui crée aussi le métier général |
| une tuile de l'accueil | `METIERS_EN_AVANT` dans `front/src/composants/TuilesMetiers.tsx` |
| une variable de configuration | `docs/configuration.md` les décrit toutes |

**Ajouter une page** : le fichier dans `front/src/pages`, sa route dans `front/src/routes.tsx`, son entrée
de menu dans `front/src/composants/sections.ts` (4 entrées au plus), ses textes dans `front/src/textes`.

**Ajouter une route au serveur** : le cas d'usage dans `application`, le contrôleur dans `web`. Chaque
route a ses tests : cas normal, erreur, sans jeton (401), mauvais rôle (403), ressource d'autrui (404).

**Ajouter une migration** : un nouveau fichier `persistence/src/main/resources/db/migration/V30__sujet.sql`
(numéro suivant, deux tirets bas). Ne jamais modifier une migration déjà appliquée : on en ajoute une.
Ajouter son numéro à la liste de `MigrationFlywayTest`. Un ajout de métier, par exemple :

```sql
INSERT INTO categorie_metier (nom, description, cree_le, modifie_le)
VALUES ('Couverture', 'Toits et charpentes', now(), now());
INSERT INTO specialite (categorie_id, nom, description, generale, cree_le, modifie_le)
SELECT id, nom, description, true, now(), now() FROM categorie_metier WHERE nom = 'Couverture';
```

## Quand ça ne marche pas

| Symptôme | Que faire |
| --- | --- |
| « port is already allocated » sur 5432 | un autre PostgreSQL tourne : changer `DATABASE_PORT` dans `.env` |
| le serveur s'arrête en nommant une variable | il manque le profil `dev` : lancer `./run.sh` |
| « Could not find a valid Docker environment » | démarrer Docker |
| le site n'atteint pas le serveur | lancer `./run.sh`, ou `BAHI27_API=http://localhost:8081 npm run dev` |
| connexion refusée (429) | 5 essais par minute : attendre une minute |

Swagger : http://localhost:8080/swagger-ui.html (se connecter avec `POST /api/auth/connexion`, puis
**Authorize** avec le jeton seul).
