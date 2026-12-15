import { NOM_APPLICATION } from './config';

/**
 * Textes légaux MODÈLES : rédigés pour donner une structure, ils ne valent pas conseil juridique.
 * Ils doivent être relus et complétés par un juriste avant toute mise en ligne. Les passages entre
 * crochets sont à remplacer par les informations réelles de l'éditeur.
 */
export type Section = readonly [titre: string, paragraphes: readonly string[]];

export const MENTIONS_LEGALES: readonly Section[] = [
  [
    'Éditeur du site',
    [
      '[Raison sociale], [forme juridique] au capital de [montant] €, immatriculée au RCS de [ville] sous le numéro [numéro], dont le siège est situé [adresse].',
      'Directeur de la publication : [nom et qualité]. Contact : [adresse e-mail de contact].',
    ],
  ],
  ['Hébergement', ['Le site est hébergé par [nom de l’hébergeur], [adresse], [téléphone].']],
  [
    'Propriété intellectuelle',
    [
      'Les contenus publiés par les utilisateurs (textes, photos) restent leur propriété ; ils accordent à l’éditeur le droit de les afficher pour le fonctionnement du service.',
    ],
  ],
];

export const CONFIDENTIALITE: readonly Section[] = [
  [
    'Responsable du traitement',
    ['[Raison sociale], [adresse]. Délégué ou référent à la protection des données : [contact].'],
  ],
  [
    'Données traitées et finalités',
    [
      'Compte : adresse e-mail, nom, prénom, téléphone facultatif, mot de passe (conservé haché, jamais en clair). Finalité : fournir le service de mise en relation (exécution du contrat).',
      'Demandes et missions : description des travaux, photos (sans position GPS), adresse d’intervention. L’adresse complète et le téléphone ne sont transmis à l’artisan qu’après acceptation de son offre.',
      'Artisans : SIRET, nom affiché, documents de vérification (supprimés après la décision de l’administrateur, au plus tard [7] jours).',
      'Sécurité : journal des actions sensibles des administrateurs, avec l’adresse IP, conservée [90] jours.',
    ],
  ],
  [
    'Destinataires',
    [
      'Les données ne sont ni vendues ni cédées. Prestataires techniques : hébergeur [nom], envoi d’e-mails [nom]. [Paiement : prestataire à préciser.]',
    ],
  ],
  [
    'Durées de conservation',
    [
      'Compte : tant qu’il est actif, puis [durée] après la dernière connexion [à définir]. Après suppression du compte, l’historique des missions est conservé sans nom, sans coordonnées et sans adresse précise.',
    ],
  ],
  [
    'Vos droits',
    [
      'Depuis « Mon compte », vous pouvez télécharger toutes vos données (portabilité) et supprimer votre compte (effacement). Pour les droits d’accès, de rectification, de limitation et d’opposition, écrivez à [adresse e-mail].',
      'Vous pouvez saisir la CNIL (www.cnil.fr) si vous estimez que vos droits ne sont pas respectés.',
    ],
  ],
  [
    'Cookies',
    [
      'Le site n’utilise qu’un cookie de session, nécessaire à la connexion, et aucun traceur publicitaire ni de mesure d’audience. [À vérifier si un outil de mesure est ajouté.]',
    ],
  ],
];

export const CGU: readonly Section[] = [
  [
    'Objet',
    [
      `${NOM_APPLICATION} met en relation des particuliers ayant des travaux à faire (clients) et des artisans professionnels. [Raison sociale] n’est pas partie au contrat de travaux conclu entre eux.`,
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
    'Responsabilité',
    [
      'L’artisan est seul responsable des travaux et de leurs garanties légales. [Limites de responsabilité de l’éditeur à rédiger.]',
    ],
  ],
  [
    'Résiliation et droit applicable',
    [
      'Chacun peut supprimer son compte à tout moment depuis « Mon compte ». Les présentes conditions sont soumises au droit français. [Médiation de la consommation : médiateur à désigner.]',
    ],
  ],
];
