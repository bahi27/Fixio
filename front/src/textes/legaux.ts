import { NOM_APPLICATION } from '../config/marque';

/**
 * Textes légaux MODÈLES : rédigés pour donner une structure, ils ne valent pas conseil juridique.
 * Ils doivent être relus et complétés par un juriste avant toute mise en ligne. Chaque
 * « À REMPLIR » attend une information réelle de l'éditeur : ne rien inventer.
 */
export type Section = readonly [titre: string, paragraphes: readonly string[]];

export const MENTIONS_LEGALES: readonly Section[] = [
  [
    'Éditeur du site',
    [
      'Raison sociale : À REMPLIR. Forme juridique et capital : À REMPLIR. SIREN : À REMPLIR. Siège : À REMPLIR.',
      'Adresse du site : À REMPLIR. Directeur de la publication : À REMPLIR. Contact : À REMPLIR.',
    ],
  ],
  ['Hébergement', ['Hébergeur : À REMPLIR. Adresse : À REMPLIR. Téléphone : À REMPLIR.']],
  [
    'Propriété intellectuelle',
    [
      'Les contenus publiés par les utilisateurs (textes, photos) restent leur propriété ; ils accordent à l’éditeur le droit de les afficher pour le fonctionnement du service.',
    ],
  ],
];

export const CONTACT: readonly Section[] = [
  ['Nous écrire', ['Adresse e-mail : À REMPLIR.', 'Adresse postale : À REMPLIR.']],
];

export const CONFIDENTIALITE: readonly Section[] = [
  [
    'Responsable du traitement',
    [
      'Raison sociale : À REMPLIR. Adresse : À REMPLIR. Délégué ou référent à la protection des données : À REMPLIR.',
    ],
  ],
  [
    'Données traitées et finalités',
    [
      'Compte : adresse e-mail, nom, prénom, téléphone facultatif, mot de passe (conservé haché, jamais en clair). Finalité : fournir le service de mise en relation (exécution du contrat).',
      'Demandes et missions : description des travaux, photos (sans information de localisation), adresse d’intervention. L’adresse complète et le téléphone ne sont transmis à l’artisan qu’après acceptation de son offre.',
      'Artisans : SIRET, nom affiché, documents de vérification (supprimés au plus tard 7 jours après la décision de l’administrateur).',
      'Sécurité : journal des actions sensibles des administrateurs, avec l’adresse IP, conservée 90 jours.',
    ],
  ],
  [
    'Destinataires',
    [
      'Les données ne sont ni vendues ni cédées. Prestataires techniques : hébergeur (À REMPLIR), envoi d’e-mails (À REMPLIR), paiement (À REMPLIR).',
    ],
  ],
  [
    'Durées de conservation',
    [
      'Compte : tant qu’il est actif, puis pendant une durée à définir après la dernière connexion (À REMPLIR). Après suppression du compte, l’historique des missions est conservé sans nom, sans coordonnées et sans adresse précise.',
    ],
  ],
  [
    'Vos droits',
    [
      'Depuis « Mon compte », vous pouvez télécharger toutes vos données (portabilité) et supprimer votre compte (effacement). Pour les droits d’accès, de rectification, de limitation et d’opposition, écrivez à l’adresse de contact (À REMPLIR).',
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
      `${NOM_APPLICATION} met en relation des particuliers ayant des travaux à faire (clients) et des artisans professionnels. L’éditeur du site (raison sociale : À REMPLIR) n’est pas partie au contrat de travaux conclu entre eux.`,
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
      'L’artisan est seul responsable des travaux et de leurs garanties légales. Limites de responsabilité de l’éditeur : À REMPLIR.',
    ],
  ],
  [
    'Résiliation et droit applicable',
    [
      'Chacun peut supprimer son compte à tout moment depuis « Mon compte ». Les présentes conditions sont soumises au droit français. Médiateur de la consommation : À REMPLIR.',
    ],
  ],
];
