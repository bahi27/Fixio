# Phase 8 : comptes et RGPD

Écrit pour l'agent qui exécute la phase et pour le porteur qui la relit. Règles : celles
d'`AGENTS.md`. Branche `phase-8` depuis `main` (tag `phase-7-terminee`).

## Tâches

1. **Port `Courriel`** (`domain.common`), message texte seul (destinataire, sujet, corps).
   Adaptateurs dans `app` : SMTP (variables d'environnement), journal (profil `dev` : le
   courriel est écrit dans les logs) et inactif (n'envoie rien). Les tests remplacent le
   port par un faux qui garde les messages en mémoire. Un échec d'envoi est journalisé et
   n'annule jamais l'action de l'utilisateur.
2. **Jetons de courriel** : table `jeton_courriel` (empreinte SHA-256 seulement, usage,
   expiration, date d'utilisation). Un jeton sert une fois ; en demander un nouveau
   invalide les précédents du même usage.
3. **Confirmation d'adresse** : un lien est envoyé à l'inscription (valable 48 h) et
   peut être renvoyé depuis la page « Mon compte ».
4. **Mot de passe oublié** : lien valable 1 h, à usage unique. La réponse est la même que
   l'adresse existe ou non (202). La réinitialisation révoque toutes les sessions.
5. **Notifications** : nouvelle offre → courriel au client ; offre acceptée → courriel à
   l'artisan. Jamais de coordonnées dans un courriel, seulement le titre et un lien.
6. **Limitation de débit** : 5 envois par heure et par adresse IP sur les routes de
   courriel (oubli, réinitialisation, confirmation, renvoi).
7. **RGPD** : export JSON de mes données (pièce jointe), suppression de mon compte après
   saisie du mot de passe, pages CGU, confidentialité et mentions légales avec des textes
   **MODÈLES** marqués « à faire valider par un juriste ».
8. **Journal d'audit** : durée de conservation des adresses IP configurable (90 jours par
   défaut), purge planifiée qui efface l'IP des lignes anciennes ; les motifs libres ne
   sont plus jamais écrits dans le journal (seulement « motif fourni »).

## Décisions (option la plus simple et la plus sûre)

- La confirmation d'adresse **ne bloque pas** la connexion : les comptes existants et les
  parcours restent utilisables. Les notifications ne partent qu'aux adresses confirmées,
  ce qui empêche d'envoyer des courriels à l'adresse d'un tiers.
- Routes publiques nouvelles (accord donné par la demande de phase) :
  `POST /api/auth/mot-de-passe-oublie`, `POST /api/auth/reinitialisation`,
  `POST /api/auth/confirmation-email`. Le jeton voyage dans le corps, jamais dans l'URL
  appelée par le site : la page du lien lit le jeton puis l'envoie au clic.
- Adresse des liens : la première origine de `BAHI27_ORIGINES_AUTORISEES` (déjà
  obligatoire), pas de nouvelle variable.
- Suppression du compte : refusée tant qu'une mission est planifiée ou en cours. Sinon,
  dans une transaction : demandes ouvertes annulées, offres en attente retirées, photos
  et documents supprimés, description des demandes effacée, rue des missions effacée,
  adresses supprimées, profil artisan anonymisé (nom, description, SIRET), compte
  anonymisé (email, nom, prénom, téléphone, mot de passe), sessions et jetons révoqués.
  Les montants, dates et statuts restent pour la comptabilité des autres parties.
  `DELETE /api/utilisateurs/moi` (désactivation) reste inchangé.
- Dépendance proposée : `spring-boot-starter-mail` (Apache-2.0), qui apporte
  `jakarta.mail-api` et `org.eclipse.angus:angus-mail` (EPL-2.0 / GPL-2.0 avec exception
  Classpath / BSD-3). Raison : client SMTP standard, aucune alternative dans le JDK.

## Critères de fin

- Build complet vert (JaCoCo 80/70, ArchUnit, Spotless), lint, typecheck, Vitest et
  Playwright + axe verts, CI à jour (variables SMTP de test), lancement réel en `dev` avec
  les courriels lus dans les logs.
- PLAN.md (section Phase 8, journal des décisions), README et
  `docs/mise-en-production.md` à jour ; rapport `docs/rapports/phase-8.md`.
