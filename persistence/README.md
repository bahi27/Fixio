# persistence

La base de données : entités JPA, requêtes et migrations Flyway. Ce module implémente les interfaces
`…Repository` et `Transaction` de `domain`.

- Pour chaque objet : `…Entity` (la table), `…Mapper` (vers le domaine), `…SpringData` (les requêtes)
  et `…RepositoryJpa` (l'implémentation de l'interface).
- Les migrations sont dans `src/main/resources/db/migration`.

**Lancer** : les migrations s'appliquent au démarrage de `app`.

**Tester** : `mvn -q -pl persistence -am verify`. Docker doit tourner : les tests démarrent un vrai
PostgreSQL avec Testcontainers.

**Ajouter une colonne ou une table** : créer une nouvelle migration `V<n>__<sujet>.sql`, puis adapter
l'entité et son mapper. Ne jamais modifier une migration publiée. Pour un index, mesurer d'abord :
`docs/decisions/007-index-mesures.md`.
