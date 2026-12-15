# app

Le point de départ : `Bahi27Application`. Ce module assemble les autres et contient ce qui dépend du
lieu où tourne l'application.

- `configuration` : assemblage des services et textes de Swagger.
- `security` : droits par route, session, CSRF, limites de débit.
- `courriel`, `paiement`, `entreprise` : services externes (SMTP, Stripe, Annuaire des entreprises),
  chacun avec une version sans service réel.
- `planification` : tâches répétées, exécutées par une seule instance à la fois.

**Lancer** : `./run.sh` à la racine, ou
`mvn -pl app spring-boot:run -Dspring-boot.run.profiles=dev` si la base tourne et que les autres
modules sont installés (`mvn -DskipTests install`).

**Tester** : `mvn -q -pl app -am verify`. Docker doit tourner. Ce module contient les tests de toute
l'API, les règles d'architecture (`ArchitectureTest`) et le rapport de couverture global.

**Ajouter une variable d'environnement** : dans `application.yml`, puis dans `docs/configuration.md`.
