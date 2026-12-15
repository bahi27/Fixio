# Coup de Pro

Plateforme qui met en relation des clients et des artisans vérifiés.

Un client dépose une demande de travaux. Les artisans du métier proposent une offre, le client en
choisit une, et une mission commence. Le client paie en ligne ; l'argent est versé à l'artisan quand
la fin de la mission est confirmée. L'administration vérifie les artisans et règle les désaccords.

- **Serveur** : Java 21, Spring Boot, PostgreSQL 17, migrations Flyway.
- **Site** : React, TypeScript, Vite.
- **Services externes, tous remplaçables** : Stripe (paiement), SMTP (e-mails), Annuaire des
  entreprises (contrôle du SIRET), ClamAV (antivirus). En développement, aucun compte n'est nécessaire.

## Lancer

Il faut un JDK 21 (Eclipse Temurin), Maven 3.9, Node.js 24 et Docker avec Compose.

```bash
./run.sh                            # base et serveur : http://localhost:8080
cd front && npm ci && npm run dev   # site : http://localhost:5173, dans un second terminal
```

Sous Windows, utiliser `run.bat`. Le pas à pas complet (compte administrateur, premier parcours,
pannes courantes) est dans [docs/demarrage.md](docs/demarrage.md).

## Tester

```bash
mvn clean verify                                              # serveur (Docker doit tourner)
cd front && npm run lint && npm run typecheck && npm test     # site
npm run e2e                                                   # parcours dans un navigateur
```

`mvn clean verify` lance les tests, vérifie le format (Spotless), les frontières entre modules
(ArchUnit) et la couverture (80 % des lignes et 70 % des branches dans chaque module). Les parcours
dans un navigateur demandent une préparation : voir [front/README.md](front/README.md).

## Architecture

Architecture hexagonale : les règles métier ne connaissent ni Spring, ni la base, ni le web.

```
front ──HTTP──> web ──> application ──> domain <── persistence, security, storage
                          (app assemble et lance le tout)
```

| Module | Rôle |
| --- | --- |
| [domain](domain/README.md) | règles métier et interfaces vers l'extérieur, sans framework |
| [application](application/README.md) | cas d'usage : qui a le droit de faire quoi, dans quel ordre |
| [persistence](persistence/README.md) | base de données et migrations |
| [web](web/README.md) | API HTTP et format des erreurs |
| [security](security/README.md) | mots de passe et jetons de session |
| [storage](storage/README.md) | fichiers sur disque et antivirus |
| [app](app/README.md) | démarrage, configuration, services externes, tâches planifiées |
| [front](front/README.md) | site web |

Chaque module est découpé par domaine : `user`, `catalog` (métiers et artisans), `request` (demandes
et offres), `mission`, `messaging`, `review`, `notification`, `payment`. Le nom de code `bahi27` sert
aux paquets et aux variables d'environnement.

L'API est décrite par Swagger : http://localhost:8080/swagger-ui.html, en développement seulement.

## Documentation

| Document | Pour |
| --- | --- |
| [Démarrage](docs/demarrage.md) | installer, lancer et essayer l'application sur son poste |
| [Vocabulaire](docs/vocabulaire.md) | les mots du métier, ceux de l'interface et ceux du code |
| [Configuration](docs/configuration.md) | les variables d'environnement et les limites |
| [Paiement](docs/paiement.md) | le trajet de l'argent et la mise en place de Stripe |
| [Mise en production](docs/mise-en-production.md) | installer, sauvegarder, surveiller, mettre à jour |
| [Décisions](docs/decisions/README.md) | les choix d'architecture et leurs raisons |
| [Modèle de données](docs/partie-1.puml), [vue d'ensemble](docs/vision-complete.puml) | diagrammes PlantUML |

## Contribuer

Une branche par sujet, des petits commits en français au format `<préfixe>(<domaine>): <description>`
(`feat`, `fix`, `test`, `refactor`, `docs`, `chore`), et un build vert à chaque commit. Une migration
publiée ne se modifie jamais : on en ajoute une nouvelle.

## Licence

Aucune licence n'est accordée pour l'instant : tous droits réservés. Les bibliothèques utilisées
gardent leur propre licence.
