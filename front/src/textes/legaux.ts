import { EDITEUR } from '../config/editeur';
import { NOM_APPLICATION } from '../config/marque';

const { hebergeur } = EDITEUR;

/**
 * Textes légaux MODÈLES : rédigés pour donner une structure, ils ne valent pas conseil juridique.
 * Ils doivent être relus et complétés par un juriste avant toute mise en ligne. Les informations
 * sur l'éditeur viennent toutes de config/editeur.ts.
 */
export type Section = readonly [titre: string, paragraphes: readonly string[]];

export const MENTIONS_LEGALES: readonly Section[] = [
  [
    'Éditeur du site',
    [
      `Raison sociale : ${EDITEUR.raisonSociale}. Forme juridique et capital : ${EDITEUR.formeJuridique}. SIREN : ${EDITEUR.siren}. Siège : ${EDITEUR.siege}.`,
      `Adresse du site : ${EDITEUR.adresseSite}. Directeur de la publication : ${EDITEUR.directeurPublication}. Contact : ${EDITEUR.contact}.`,
    ],
  ],
  [
    'Hébergement',
    [
      `Hébergeur : ${hebergeur.nom}, ${hebergeur.adresse}. Téléphone : ${hebergeur.telephone}.`,
      `Lieu du serveur : ${EDITEUR.lieuServeur} (provisoire).`,
    ],
  ],
  [
    'Propriété intellectuelle',
    [
      'Les contenus publiés par les utilisateurs (textes, photos) restent leur propriété ; ils accordent à l’éditeur le droit de les afficher pour le fonctionnement du service.',
    ],
  ],
];

export const CONTACT: readonly Section[] = [
  [
    'Nous écrire',
    [
      'Pour toute question sur le service, vos données ou un problème avec une mission, écrivez-nous à l’adresse e-mail indiquée plus bas.',
      `Adresse postale : ${EDITEUR.siege}.`,
    ],
  ],
];

/** Tant que le serveur est hors de l'Union européenne, la personne doit le savoir avant de s'inscrire. */
const TRANSFERT_HORS_UNION: Section = [
  'Hébergement hors de l’Union européenne',
  [
    `Vos données sont hébergées hors de l’Union européenne, sur un serveur situé à ${EDITEUR.lieuServeur}, tant que ce serveur n’a pas été déplacé. L’Australie ne fait pas l’objet d’une décision d’adéquation de la Commission européenne.`,
    'Garanties encadrant ce transfert : À REMPLIR.',
  ],
];

export const CONFIDENTIALITE: readonly Section[] = [
  [
    'Responsable du traitement',
    [
      `Raison sociale : ${EDITEUR.raisonSociale}. Adresse : ${EDITEUR.siege}. Contact : ${EDITEUR.contact}. Délégué ou référent à la protection des données : À REMPLIR.`,
    ],
  ],
  [
    'Données traitées et finalités',
    [
      'Compte : adresse e-mail, nom, prénom, téléphone (facultatif pour un client, demandé à un artisan), photo de profil facultative, mot de passe (conservé haché, jamais en clair). Finalité : fournir le service de mise en relation (exécution du contrat).',
      'Changement d’adresse e-mail : il demande votre mot de passe, puis une confirmation envoyée à la nouvelle adresse. L’ancienne reste en place jusque-là.',
      'Photo de profil : l’analyse antivirus et le retrait de la position sont faits à l’envoi. La photo d’un artisan est visible des clients qui ont reçu son offre ; celle d’un client, seulement de l’artisan de sa mission. Vous pouvez la retirer à tout moment.',
      'Demandes et missions : description des travaux, photos (sans information de localisation), adresse d’intervention. L’adresse complète et le téléphone ne sont transmis à l’artisan qu’après acceptation de son offre.',
      'Artisans : SIRET, nom affiché, moyens de paiement acceptés, documents de vérification (supprimés au plus tard 7 jours après la décision de l’administrateur).',
      'Attestation d’assurance de l’artisan : facultative, lue par l’administrateur seul et jamais montrée aux clients. Elle est gardée jusqu’à son remplacement, son retrait ou la suppression du compte.',
      'Administration : l’administrateur voit les coordonnées d’un compte (e-mail, nom, prénom, téléphone) pour la modération et le support. Chaque ouverture d’une fiche est inscrite au journal. Il ne voit jamais le mot de passe.',
      'Sécurité : journal des actions sensibles des administrateurs, avec l’adresse IP, conservée 90 jours.',
    ],
  ],
  [
    'Destinataires',
    [
      `Les données ne sont ni vendues ni cédées. Prestataires techniques : hébergeur (${hebergeur.nom}), envoi d’e-mails (${EDITEUR.envoiCourriels}). Le site ne traite aucun paiement : le client paie l’artisan directement.`,
    ],
  ],
  ...(EDITEUR.serveurHorsUnionEuropeenne ? [TRANSFERT_HORS_UNION] : []),
  [
    'Durées de conservation',
    [
      `Compte : tant qu’il est actif, puis pendant une durée à définir après la dernière connexion (${EDITEUR.conservationCompte}).`,
      'Après suppression du compte, l’historique des missions est conservé sans nom, sans coordonnées et sans adresse précise.',
    ],
  ],
  [
    'Vos droits',
    [
      `Depuis « Mon compte », vous pouvez télécharger vos données, photo de profil comprise (portabilité), et supprimer votre compte (effacement). Pour les droits d’accès, de rectification, de limitation et d’opposition, écrivez à ${EDITEUR.contact}.`,
      'Vous pouvez saisir la CNIL (www.cnil.fr) si vous estimez que vos droits ne sont pas respectés.',
    ],
  ],
  [
    'Cookies',
    [
      'Le site n’utilise qu’un cookie de session, nécessaire à la connexion, et aucun traceur publicitaire ni de mesure d’audience.',
    ],
  ],
];

export const CGU: readonly Section[] = [
  [
    'Objet',
    [
      `${NOM_APPLICATION} met en relation des particuliers ayant des travaux à faire (clients) et des artisans professionnels. L’éditeur du site (raison sociale : ${EDITEUR.raisonSociale}) n’est pas partie au contrat de travaux conclu entre eux.`,
    ],
  ],
  [
    'Comptes',
    [
      'L’inscription est gratuite et réservée aux personnes majeures. Chacun garde ses identifiants secrets et signale tout usage frauduleux.',
      'Les artisans déclarent un SIRET actif ; leur profil n’est visible qu’après vérification par un administrateur.',
    ],
  ],
  [
    'Règles de publication',
    [
      'Les demandes, offres et photos doivent être exactes, sans coordonnées avant l’acceptation d’une offre, et sans contenu illicite. L’administrateur peut masquer une demande ou suspendre un compte qui ne respecte pas ces règles.',
    ],
  ],
  [
    'Paiement',
    [
      'Le client paie l’artisan directement, par un moyen que l’artisan accepte. Le site ne reçoit, ne retient et ne rembourse aucune somme, et ne prend aucune commission. L’artisan remet sa facture au client.',
    ],
  ],
  [
    'Responsabilité',
    [
      `L’artisan est seul responsable des travaux et de leurs garanties légales. Limites de responsabilité de l’éditeur : ${EDITEUR.limitesResponsabilite}.`,
    ],
  ],
  [
    'Résiliation et droit applicable',
    [
      `Chacun peut supprimer son compte à tout moment depuis « Mon compte ». Les présentes conditions sont soumises au droit français. Médiateur de la consommation : ${EDITEUR.mediateur}.`,
    ],
  ],
];
