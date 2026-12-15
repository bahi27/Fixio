# domain

Les règles du métier : ce qu'est une demande, quand une offre peut être acceptée, combien l'artisan
reçoit. Java seul : ni Spring, ni base de données, ni web (un test ArchUnit le vérifie).

- Un paquet par domaine : `user`, `catalog`, `request`, `mission`, `messaging`, `review`,
  `notification`, `payment`. `common` contient ce que tous partagent : erreurs, pagination, audit.
- Les interfaces vers l'extérieur sont ici : `…Repository`, `FileStorage`, `Paiement`, `Courriel`,
  `Antivirus`, `Transaction`. Les autres modules les implémentent.

**Lancer** : ce module ne se lance pas seul.

**Tester** : `mvn -q -pl domain verify` (quelques secondes, sans Docker).

**Ajouter une règle** : l'écrire dans l'objet concerné (par exemple `Demande.publier`), jamais dans un
contrôleur. Une règle refusée lève `RegleMetierException`. Ajouter un test nommé comme une phrase.
