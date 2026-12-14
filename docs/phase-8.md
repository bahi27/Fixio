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

### Décisions prises pendant la réalisation

- Le jeton des liens est placé après `#` (`/reinitialisation#jeton=…`) : le navigateur ne
  l'envoie jamais au serveur avec l'adresse de la page ni dans l'en-tête Referer. La page
  de confirmation demande un clic : un antivirus qui ouvre le lien ne confirme rien.
- L'adaptateur SMTP envoie en tâche de fond (file de 200, un fil) : la réponse a la même
  durée que l'adresse existe ou non, et une panne SMTP n'échoue jamais l'action. STARTTLS
  exigé, délais de 10 s. Pas de bean `JavaMailSender` : la santé ne dépend pas du SMTP.
- Mode `journal` refusé hors du profil `dev` au démarrage (il écrirait les liens dans les
  logs) ; mode `inactif` admis (choix explicite de l'exploitant).
- Un lien de réinitialisation réussi confirme aussi l'adresse et lève le verrouillage.
- Un seul compteur de débit « courriel » (5 par heure et par IP) pour les quatre routes.
- Suppression : refusée avec 400 (règle métier) quand une mission est planifiée ou en
  cours, ou quand le mot de passe est faux. Le profil artisan reste (historique des
  offres) avec le SIRET nul (V14 rend la colonne facultative), le nom « Compte supprime »
  et le statut REFUSE, donc hors de toute recherche. Les adresses déjà supprimées voient
  aussi leur rue effacée (nouvelle méthode du port `AdresseRepository`). Les fichiers sont
  effacés après la transaction : un échec laisse un orphelin (nettoyé en phase 12), jamais
  une ligne incohérente. Événement `COMPTE_SUPPRIME` au journal.
- Export : les missions n'exportent que la ville et le code postal (pour un artisan, la rue
  est celle du client) ; les offres reçues par un client ne sont pas exportées (données de
  l'artisan).
- Journal : le port `Audit` gagne `oublierAdressesIp` ; la migration V15 remplace la
  fonction du déclencheur pour n'admettre que le passage de `adresse_ip` à NULL, le reste
  de la ligne inchangé. La règle ArchUnit `auditEnAjoutSeulement` (noms interdits)
  n'est pas modifiée ; le test qui verrouillait les méthodes du dépôt Spring liste
  désormais `save` et `oublierAdressesIp`. Les motifs libres sont journalisés
  « motif fourni » (`EvenementAudit.avecMotif`) ; le texte reste dans sa table métier.
- Pages légales : textes dans `front/src/textesLegaux.ts`, à part de `textes.ts` car ils
  seront remplacés en bloc par le juriste.
- Le travail des tâches 1 à 8 est sur une seule branche `feature/user-courriel` (les
  tâches partagent les mêmes services) : écart à la règle « une branche par tâche », noté.

## Critères de fin

- Build complet vert (JaCoCo 80/70, ArchUnit, Spotless), lint, typecheck, Vitest et
  Playwright + axe verts, CI à jour (variables SMTP de test), lancement réel en `dev` avec
  les courriels lus dans les logs.
- PLAN.md (section Phase 8, journal des décisions), README et
  `docs/mise-en-production.md` à jour ; rapport `docs/rapports/phase-8.md`.
