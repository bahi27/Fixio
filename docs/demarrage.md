# Démarrage sur un poste de développement

De zéro à un premier parcours complet. Toutes les commandes se lancent depuis la racine du dépôt.

## 1. Installer les outils

| Outil | Version | Vérifier |
| --- | --- | --- |
| JDK Eclipse Temurin | 21 | `java -version` |
| Maven | 3.9 ou plus | `mvn -version` |
| Node.js | 24 | `node -v` |
| Docker et Compose | récents | `docker compose version` |

## 2. Choisir le compte administrateur

```bash
cp .env.example .env
```

Dans `.env`, remplir `BAHI27_ADMIN_EMAIL` et `BAHI27_ADMIN_MOT_DE_PASSE` (12 caractères au moins).
Le compte est créé au premier lancement ; changer la variable ensuite ne change pas le mot de passe.
Sans ces deux valeurs, tout fonctionne, mais sans administrateur. Git ignore `.env`.

## 3. Lancer le serveur

```bash
./run.sh
```

Le script démarre PostgreSQL, construit le projet sans les tests et lance l'application. Pour vérifier :

```bash
curl http://localhost:8080/actuator/health     # {"status":"UP"}
```

## 4. Lancer le site

Dans un second terminal :

```bash
cd front
npm ci
npm run dev
```

Ouvrir http://localhost:5173.

## 5. Essayer un parcours complet

Utiliser deux navigateurs, ou une fenêtre privée, pour garder deux comptes ouverts.

1. **Créer un compte** client et un compte artisan. Les e-mails ne partent pas : leur contenu, liens
   compris, s'affiche dans le terminal du serveur.
2. **Artisan** : créer son profil (les 14 chiffres d'un vrai SIRET), puis ajouter un métier.
3. **Administrateur** : Vérifications, puis approuver l'artisan.
4. **Client** : déposer une demande dans ce métier, puis la publier.
5. **Artisan** : Demandes disponibles, puis envoyer une offre.
6. **Client** : accepter l'offre, puis payer la mission. Le paiement est simulé, aucune carte.
7. **Artisan** : fixer la date, commencer, terminer.
8. **Client** : confirmer la fin. L'argent est versé si l'artisan a activé ses versements.

## 6. Appeler l'API avec Swagger

Ouvrir http://localhost:8080/swagger-ui.html, puis :

1. exécuter `POST /api/auth/connexion` ;
2. copier la valeur de `jeton` ;
3. cliquer sur **Authorize** et coller le jeton seul, sans `Bearer`.

Le jeton vaut 24 heures. La déconnexion le révoque.

## 7. Lancer les tests

```bash
mvn clean verify                            # tout le serveur
mvn -q -pl domain -am verify                # un module et ceux dont il dépend
cd front && npm run lint && npm run typecheck && npm test
```

Les parcours dans un navigateur sont expliqués dans `front/README.md`.

## Commandes utiles

```bash
mvn spotless:apply                          # remettre le code Java en forme
cd front && npm run format                  # remettre le code du site en forme
docker compose up -d --wait                 # la base seule
docker compose down                         # arrêter la base, les données restent
docker compose --profile antivirus up -d    # base et antivirus (BAHI27_ANTIVIRUS_MODE=clamav)
```

Le rapport de couverture est dans `app/target/site/jacoco-aggregate/index.html`.

## Quand ça ne marche pas

| Symptôme | Cause probable | Que faire |
| --- | --- | --- |
| « port is already allocated » sur 5432 | un autre PostgreSQL tourne | changer `DATABASE_PORT` dans `.env` |
| Le serveur s'arrête en nommant une variable | lancé sans le profil `dev` | utiliser `./run.sh` |
| Les tests échouent avec « Could not find a valid Docker environment » | Docker arrêté | démarrer Docker |
| Le site affiche une erreur de connexion au serveur | serveur arrêté ou autre adresse | lancer `./run.sh`, ou `BAHI27_API=http://localhost:8081 npm run dev` |
| Connexion refusée plusieurs fois (429) | 5 essais par minute | attendre une minute |
