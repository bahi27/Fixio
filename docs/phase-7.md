# Phase 7 : compléments d'authentification, vérification artisan et administration

Branche : `phase-7` (créée depuis `main` après la fusion de `phase-6` et le tag
`phase-6-terminee`). Préfixes de commit : `(web)` pour le front, `(securite)` pour le back.
Autonome : pas d'arrêt pour question. Chaque choix ouvert prend l'option la plus sûre et la
plus simple, et il est noté dans le rapport final et dans le Journal des décisions de `PLAN.md`.

## Tâches

1. **Mot de passe visible à la demande** : bouton « œil » sur la connexion et l'inscription.
   C'est un vrai `<button type="button">`, avec un `aria-label` fixe (« Afficher le mot de
   passe ») et `aria-pressed` qui dit s'il est affiché (motif ARIA d'un bouton bascule). Il
   s'utilise au clavier, et le champ revient masqué après l'envoi.

2. **Vérification de l'artisan**
   - SIRET : 14 chiffres et clé de Luhn (déjà en place depuis la phase 2). Il est contrôlé dans
     l'API publique Annuaire des entreprises (`recherche-entreprises.api.gouv.fr`) derrière un
     port `VerificationEntreprise`. L'adaptateur HTTP est remplaçable, avec un délai maximal.
     Les tests utilisent un faux adaptateur et ne font jamais d'appel réseau.
   - Documents : envoi facultatif de 1 à 3 documents (JPEG, PNG ou PDF, 5 Mo au plus). Le type
     est reconnu par le contenu. Les fichiers passent par le port `FileStorage`, dans un espace
     **privé** distinct des photos. Ils ne sont jamais servis publiquement : seul l'ADMIN les
     lit, par un endpoint authentifié. Ils sont supprimés automatiquement après la décision,
     dans un délai configurable.
   - Statuts : EN_ATTENTE, VERIFIE, REFUSE. Un refus porte un motif, que l'artisan voit.

3. **Administration** (rôle ADMIN seulement, refus testé pour les autres rôles), API et écrans :
   - artisans à vérifier, avec leurs documents et le résultat de l'annuaire ;
   - utilisateurs, avec suspension et réactivation ; une suspension révoque toutes les sessions ;
   - demandes, offres et missions, avec filtres et pagination (20 par défaut, 50 au plus) ;
   - masquage d'une demande ;
   - annulation d'une mission avec un motif.

4. **Journal d'audit** : table en ajout seulement (aucune modification ni suppression par
   l'application, et la base le refuse aussi), port `Audit`. Chaque ligne donne l'acteur,
   l'action, la cible, la date et l'adresse IP. Écran admin de consultation avec filtres. Aucun
   mot de passe ni jeton n'est jamais journalisé.

5. **Tests** : unitaires, intégration Testcontainers, ArchUnit, Playwright (l'artisan envoie un
   document, l'admin approuve, l'artisan peut proposer une offre), axe sans violation critique.

## Règles

Celles d'`AGENTS.md`. JaCoCo 80 % des lignes et 70 % des branches par module. Petits commits,
une branche `feature/<domaine>-<sujet>` par tâche, fusionnée en `--no-ff` quand elle est verte.
`main` n'est pas touché.

## Rapport final

Ce qui est fait et ce qui ne l'est pas, les écarts, les vérifications à faire à la main et les
risques RGPD restants.
