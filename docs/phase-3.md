# Phase 3 : module `request`

Les règles permanentes (Git, tests, économie, honnêteté) sont dans AGENTS.md.
Ce fichier ne contient que le propre de cette phase.

## Périmètre

- Module `request` (demandes, pièces jointes, offres) et nouveau module Maven
  `storage` (stockage sur disque).
- Hors périmètre : mission, payment, review, messaging, notification, dispute.
- L'acceptation d'une offre ne crée PAS de mission dans cette phase.
- Liens entre modules par id. Un domaine n'utilise jamais le `domain` ni la
  `persistence` d'un autre : il passe par les services de son `application`, en
  échangeant des ids et de petits records. ArchUnit le vérifie.
- Tests de `application` : faux repositories écrits à la main, pas de Mockito.

## Préparation (avant la tâche 1, un commit chacun)

1. `docs(projet)` : dans docs/partie-1.puml ET docs/vision-complete.puml,
   remplacer la note sur ATTRIBUEE par : "ATTRIBUEE = une offre a été acceptée.
   La mission est créée à partir de la phase 4." Rien d'autre.
2. `docs(plan)` : aligner la phase 3 de PLAN.md sur les tâches ci-dessous,
   sans rien cocher.
3. Lister (sans modifier) les tests qui forcent un profil ou une propriété
   (@ActiveProfiles, @TestPropertySource, propriétés de @SpringBootTest) :
   fichier et raison. Écrire la liste dans la conversation.

## Rôles et visibilité

- Un seul rôle par endpoint. Demandes : CLIENT. Offres : ARTISAN.
  ADMIN n'a accès à aucun endpoint client ni artisan (403).
- Ressource d'un autre utilisateur : 404, jamais 403.
- Un artisan qui consulte les demandes ne voit JAMAIS nom, prénom, email,
  téléphone ni adresse complète du client. Il voit : titre, description,
  budget, urgence, date souhaitée, spécialité, ville, code postal.
- Un client qui consulte les offres voit seulement les champs publics de
  l'artisan (nom d'affichage, note, tarif indicatif, ville). Jamais SIRET,
  email, téléphone ni nom légal.

## Règles des demandes

- Statuts : BROUILLON, PUBLIEE, ATTRIBUEE, TERMINEE, ANNULEE.
  Transitions de cette phase : BROUILLON vers PUBLIEE ou ANNULEE ;
  PUBLIEE vers ATTRIBUEE ou ANNULEE. Tout le reste est refusé.
- Modifiable seulement en BROUILLON.
- Publication : titre, description, spécialité existante, adresse du client et
  budget valides. Budget min et max positifs, min <= max. Date souhaitée dans le
  futur. Longueurs maximales sur titre et description.
- Annuler une demande PUBLIEE passe ses offres EN_ATTENTE à REFUSEE.

## Règles des offres

- ARTISAN au statut VERIFIE seulement, et seulement si la spécialité de la
  demande figure dans son profil. Offre possible uniquement sur une demande
  PUBLIEE.
- Une seule offre par artisan et par demande, quel que soit son statut
  (unicité en base). Modifiable tant qu'elle est EN_ATTENTE. Une offre RETIREE
  ne peut pas être refaite sur la même demande.
- Prix strictement positif en centimes avec un plafond raisonnable. Durée
  estimée positive. Expiration dans le futur, 30 jours au plus.
- Expiration automatique (EN_ATTENTE vers EXPIREE) par tâche planifiée, testée.
- Accepter : client propriétaire, offre EN_ATTENTE non expirée, demande PUBLIEE.
  Dans UNE transaction : offre ACCEPTEE, les autres REFUSEE, demande ATTRIBUEE.
  Jamais deux offres ACCEPTEE, même avec deux requêtes simultanées.

## Pièces jointes et module `storage`

- `storage` : implémentation locale de FileStorage (interface dans `domain`).
  Dépend de `domain` seulement, assemblé dans `app`. Dossier fourni par une
  variable d'environnement (valeur de développement dans .env.example, dossier
  ignoré par Git). Tests avec dossier temporaire.
- Seulement JPEG, PNG, WebP. Vérifier le CONTENU (signature des premiers octets),
  jamais seulement l'extension ou le type annoncé, sans nouvelle librairie.
  5 Mo par fichier, 5 fichiers par demande, limites multipart configurées.
- Clé de stockage = UUID généré par le serveur. Le nom d'origine sert
  uniquement à l'affichage, nettoyé, jamais dans un chemin. Aucun accès hors du
  dossier de stockage.
- Téléchargement par endpoint protégé, jamais en accès direct au dossier.
  Autorisés : le client propriétaire ; les artisans VERIFIE de la bonne
  spécialité tant que la demande est PUBLIEE ; après ATTRIBUEE, seulement le
  client et l'artisan de l'offre acceptée. Réponse avec le bon Content-Type et
  X-Content-Type-Options: nosniff.
- Ajout et suppression : propriétaire, demande en BROUILLON.

## Tâches

ÉTAPE A : métier
1. `domain` : Demande, PieceJointe, Offre, NiveauUrgence, StatutDemande,
   StatutOffre, interfaces DemandeRepository, OffreRepository,
   PieceJointeRepository, FileStorage, avec les règles dans les classes.
   Tests unitaires de chaque règle.

ÉTAPE B : ARRÊT OBLIGATOIRE (aucun code avant ma réponse)
2. Propose, avec options et recommandation :
   a) Adresse de la demande : copier ville et code postal dans la demande à la
      création (avec adresseId), ou lire dans `user`. Comment vérifier que
      l'adresse appartient au client. Quand l'adresse complète est révélée à
      l'artisan retenu (sans l'implémenter). Le diagramme doit-il changer ?
   b) Garantie en base de jamais deux offres ACCEPTEE sur une demande, même en
      concurrence. Solution propre à PostgreSQL ou non. Test de concurrence.
   c) Mission en phase 4 : comment sa création sera déclenchée dans la même
      transaction que l'acceptation, sans que `request` dépende de `mission`.
      Décris seulement le point d'extension, n'implémente rien.
   d) Demandes vues par l'artisan : comment obtenir ses spécialités et son
      statut depuis `catalog` (via son service d'application) et la requête
      paginée qui en résulte.
   Pose UNE question de validation globale et attends.

ÉTAPE C : après ma réponse
3. `persistence` : migrations, entités JPA, mappers à la main, implémentations
   des Repository, un test Testcontainers par repository (aller-retour,
   unicité d'une offre par artisan et demande, contraintes, pagination).
4. `storage` : tests de chemin interdit ("../"), nom hostile, fichier absent.
5. Demandes côté client : créer en BROUILLON, modifier, publier, annuler,
   lister les siennes (paginé), voir le détail d'une des siennes.
6. Pièces jointes : ajouter, lister, télécharger, supprimer. Tests : mauvais
   type, texte nommé .png, fichier trop gros, trop de fichiers, nom hostile,
   autre client, artisan non autorisé.

POINT D'ÉTAPE (arrêt obligatoire) après la tâche 6
7. Rapport COURT : ce qui fonctionne, git log --oneline --graph de la phase,
   fin de mvn -q clean verify, couverture par module, écarts, décisions prises
   seul. Écrire "POINT D'ÉTAPE" et s'arrêter. Je ferai /clear : PLAN.md et Git
   doivent suffire pour reprendre.

ÉTAPE D : après mon "continue"
8. Demandes vues par l'artisan : PUBLIEE de sa spécialité, ARTISAN VERIFIE
   seulement, DTO sans aucune donnée personnelle du client.
9. Offres : proposer, modifier, retirer ; l'artisan voit les siennes.
10. Le client consulte les offres reçues (DTO publics).
11. Acceptation (une transaction) et annulation d'une demande PUBLIEE.
    Test de concurrence : deux acceptations simultanées, une seule réussit.
12. Expiration des offres par tâche planifiée, avec tests.
Swagger : chaque endpoint documenté (résumé, codes de retour, rôle requis).

ÉTAPE E : fin de phase
13. Seuil JaCoCo 80 % lignes / 70 % branches par module, tableau par module,
    aucune exclusion sans la lister et la justifier.
14. Mettre à jour PLAN.md, le Journal des décisions, AGENTS.md et le README.
    Ajouter à la phase 5 : quotas de pièces jointes par utilisateur, antivirus,
    nettoyage des fichiers orphelins, limitation du débit, expiration
    automatique des demandes dont la date est passée.
15. Scénario réel avec ./run.sh : un client, deux artisans vérifiés, une
    demande avec photo, publication, deux offres, acceptation d'une, contrôle
    des statuts et de la non-fuite.

## Rapport de fin de phase (puis s'arrêter, ne pas commencer la phase 4)

En langage simple : ce qui fonctionne ; comment je le vérifie moi-même
(commandes, appels Swagger, résultats attendus) ; git log --oneline --graph ;
dépendances ajoutées (module, licence, raison) ; décisions prises seul ; écarts
par rapport aux consignes (même s'il n'y en a aucun) ; tests de non-fuite et de
sécurité par endpoint ; couverture par module ; ce qui est fragile ;
mvn dependency:tree -pl domain -Dscope=compile ; tâches de la phase 4.