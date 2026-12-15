# application

Les cas d'usage : « publier une demande », « accepter une offre », « confirmer la fin ». Chaque service
vérifie les droits, appelle les règles de `domain`, puis enregistre par les interfaces du domaine.

- Un paquet par domaine, comme `domain`, plus `audit` (journal) et `rgpd` (export, suppression).
- Pas de Spring ici : les services sont assemblés dans `app/…/configuration`.
- Une ressource absente ou d'un autre utilisateur donne la même erreur, `RessourceIntrouvableException`.

**Lancer** : ce module ne se lance pas seul.

**Tester** : `mvn -q -pl application -am verify` (sans Docker). Les tests utilisent des dépôts en
mémoire, les classes `Fake…`.

**Ajouter un cas d'usage** : une méthode publique dans le service du domaine. Si elle écrit plusieurs
lignes, l'envelopper dans le port `Transaction`. `mission` peut utiliser `request`, jamais l'inverse.
