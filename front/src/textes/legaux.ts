import { EDITEUR } from '../config/editeur';
import { NOM_APPLICATION } from '../config/marque';

const { hebergeur } = EDITEUR;

/**
 * Textes légaux du site. Ils n'ont pas été relus par un juriste. Ils décrivent ce que le code fait
 * vraiment : les corriger quand le code change. Les informations sur l'éditeur viennent de
 * config/editeur.ts.
 */
export type Section = readonly [titre: string, paragraphes: readonly string[]];

export const MENTIONS_LEGALES: readonly Section[] = [
  [
    'Éditeur du site',
    [
      `Le site ${EDITEUR.adresseSite} est édité par un particulier, à titre non professionnel. Contact : ${EDITEUR.contact}.`,
      'L’éditeur a choisi de rester anonyme, comme le permet l’article 1-1 de la loi du 21 juin 2004 pour la confiance dans l’économie numérique. Son identité est connue de l’hébergeur indiqué ci-dessous.',
    ],
  ],
  [
    'Hébergement',
    [
      `Hébergeur : ${hebergeur.nom}, ${hebergeur.adresse}. Téléphone : ${hebergeur.telephone}.`,
      `Lieu du serveur : ${EDITEUR.lieuServeur}.`,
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
    ],
  ],
  [
    'Signaler un contenu',
    [
      'Pour signaler un texte, une photo ou un comportement illicite, écrivez à la même adresse en précisant la page concernée et la raison. L’administrateur peut masquer le contenu ou suspendre le compte.',
    ],
  ],
];

/** Tant que le serveur est hors de l'Union européenne, la personne doit le savoir avant de s'inscrire. */
const TRANSFERT_HORS_UNION: Section = [
  'Hébergement hors de l’Union européenne',
  [
    `Vos données sont hébergées hors de l’Union européenne, sur un serveur situé à ${EDITEUR.lieuServeur}, tant que ce serveur n’a pas été déplacé.`,
    'L’Australie ne fait pas l’objet d’une décision d’adéquation de la Commission européenne : vos données peuvent y être moins bien protégées que dans l’Union. Si vous ne le souhaitez pas, ne créez pas de compte.',
  ],
];

export const CONFIDENTIALITE: readonly Section[] = [
  [
    'Responsable du traitement',
    [
      `Le particulier qui édite le site est responsable du traitement de vos données. Pour toute question à leur sujet, écrivez à ${EDITEUR.contact}.`,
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
      'Invitation d’un artisan : l’administrateur peut préparer sa fiche (SIRET, téléphone, nom de l’entreprise, ville, métier) et lui envoyer un lien. Aucun compte n’est créé sans sa validation ; sans réponse, la fiche est effacée au bout de 7 jours.',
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
      'Compte : jusqu’à ce que vous le supprimiez depuis « Mon compte ». Un compte inutilisé n’est pas supprimé automatiquement.',
      'Après suppression du compte, l’historique des missions est conservé sans nom, sans coordonnées et sans adresse précise.',
    ],
  ],
  [
    'Vos droits',
    [
      `Depuis « Mon compte », vous pouvez télécharger vos données, photo de profil comprise (portabilité), et supprimer votre compte (effacement). Pour les droits d’accès, de rectification, de limitation et d’opposition, écrivez à ${EDITEUR.contact}. Vous recevez une réponse dans un délai d’un mois.`,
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
      `${NOM_APPLICATION} met en relation des particuliers ayant des travaux à faire (clients) et des artisans professionnels. L’éditeur du site n’est pas partie au contrat de travaux conclu entre eux.`,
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
      'L’artisan est seul responsable des travaux, de ses assurances et de ses garanties légales. La vérification d’un artisan porte sur l’existence de son entreprise, pas sur la qualité de ses travaux.',
      'Le site est gratuit et fourni en l’état : il peut être interrompu, et l’éditeur ne garantit ni le nombre d’offres reçues ni leur prix. Rien ici n’écarte une responsabilité que la loi interdit d’écarter.',
    ],
  ],
  [
    'Résiliation et droit applicable',
    [
      'Chacun peut supprimer son compte depuis « Mon compte », sauf pendant une mission planifiée ou en cours. Les présentes conditions sont soumises au droit français.',
      'En cas de litige sur les travaux, écrivez d’abord à l’artisan. S’il n’est pas résolu, l’artisan, comme tout professionnel, doit vous indiquer un médiateur de la consommation, gratuit pour vous.',
    ],
  ],
];
