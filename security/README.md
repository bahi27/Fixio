# security

Deux outils derrière des interfaces du domaine : le hachage des mots de passe (`BCryptPasswordHasher`)
et les jetons de session (`JetonServiceOpaque`).

- Un jeton est une suite aléatoire de 32 octets. La base n'en garde que l'empreinte : une copie de la
  base ne permet pas de se connecter.
- Les droits par route et les en-têtes de sécurité ne sont pas ici, mais dans `app/…/security`.

**Lancer** : ce module ne se lance pas seul.

**Tester** : `mvn -q -pl security -am verify` (sans Docker).

**Ajouter une fonctionnalité** : seulement ce qui touche au hachage ou aux jetons. Une nouvelle
interface se déclare d'abord dans `domain`.
