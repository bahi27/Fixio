# Vocabulaire

Un mot par idée, le même partout dans le site. Le code garde parfois un mot plus ancien ou plus
technique : la dernière colonne fait le lien. Les textes du site sont tous dans `front/src/textes.ts`.

## Les mots du métier

| Mot affiché | Sens | Dans le code |
| --- | --- | --- |
| Client | personne qui a des travaux à faire | rôle `CLIENT` |
| Artisan | professionnel qui cherche des chantiers | rôle `ARTISAN`, `ProfilArtisan` |
| Métier | travail précis, par exemple « Chauffe-eau » | `Specialite`, rangée dans une `CategorieMetier` |
| Demande | travaux décrits par un client | `Demande` |
| Offre | prix et durée proposés par un artisan pour une demande | `Offre` |
| Mission | travaux confiés à un artisan, créée quand une offre est acceptée | `Mission` |
| Intervention | le travail sur place, à la date de la mission | `planification`, `demarrage`, `fin` |
| Paiement | argent payé par le client pour une mission | `PaiementMission` |
| Versement | argent envoyé à l'artisan, commission déduite | `TransfertArtisan` |
| Compte de versement | compte de l'artisan chez le prestataire de paiement | `CompteVersement` |
| Commission du site | part gardée par la plateforme | `Commission` |
| Contestation, paiement contesté | le client conteste le paiement auprès de sa banque | `litige` |
| Vérification | contrôle du SIRET et des documents avant les premières offres | `StatutVerification` |
| Avis | note de 1 à 5 et commentaire du client après une mission | `Avis` |
| Message signalé | message qu'un participant trouve anormal | `signalement` |
| Journal | liste des actions sensibles, réservée à l'administration | `audit` |

## Les mots des pages de détail

| Mot affiché | Sens |
| --- | --- |
| Prochaine étape | une phrase : ce que la personne doit faire ou attendre |
| Autres actions | menu des actions secondaires |
| Zone sensible | actions qui annulent ou retirent, toujours avec confirmation |
| Résumé, Messages, Paiement, Historique, Documents, Photos, Avis, Offres reçues | noms des sections, les mêmes partout |

## Les statuts

| Élément | Affiché (valeur dans le code) |
| --- | --- |
| Demande | Brouillon (`BROUILLON`), Publiée (`PUBLIEE`), Artisan choisi (`ATTRIBUEE`), Terminée (`TERMINEE`), Annulée (`ANNULEE`) |
| Offre | En attente (`EN_ATTENTE`), Acceptée (`ACCEPTEE`), Refusée (`REFUSEE`), Retirée (`RETIREE`), Expirée (`EXPIREE`) |
| Mission | Planifiée (`PLANIFIEE`), En cours (`EN_COURS`), Terminée (`TERMINEE`), Annulée (`ANNULEE`) |
| Paiement | En attente (`EN_ATTENTE`), Payé (`PAYE`), Fin confirmée (`LIBERE`), Remboursé (`REMBOURSE`) |
| Versement | Compte à activer (`EN_ATTENTE_COMPTE`), En cours (`EN_COURS`), À relancer (`A_RELANCER`), Versé (`EFFECTUE`), Annulé (`ANNULE`) |
| Compte de versement | En attente (`EN_ATTENTE`), Actif (`ACTIF`), À compléter (`RESTREINT`) |
| Vérification | En attente (`EN_ATTENTE`), Vérifié (`VERIFIE`), Refusé (`REFUSE`) |
| Compte | Actif (`ACTIF`), Suspendu (`SUSPENDU`), Désactivé (`DESACTIVE`) |

## Les mots à ne pas afficher

| Ne pas écrire | Écrire |
| --- | --- |
| libérer le paiement, transfert, virement | verser à l'artisan, versement |
| séquestre, fonds bloqués | « nous gardons l'argent jusqu'à la fin de la mission » |
| litige, dispute | contestation, paiement contesté |
| onboarding, compte Connect | inscription, compte de versement |
| modération, modérer | masquer, classer le signalement |
| spécialité | métier |
| attribuée | artisan choisi |
| email, mail | e-mail |
