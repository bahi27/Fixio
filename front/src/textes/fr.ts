import { NOM_APPLICATION } from '../config/marque';

/**
 * Textes de l'accueil et de la page « Sécurité et confiance ». Avant d'écrire une promesse ici,
 * vérifiez dans le code qu'elle est tenue : ni chiffre, ni garantie, ni « 100 % ».
 */

export const accueil = {
  titre: 'Un pro de confiance pour vos réparations',
  accroche:
    'Serrure, fuite, panne, peinture : décrivez votre problème et recevez des offres d’artisans vérifiés près de chez vous.',
  illustration: 'Une maison où travaillent plusieurs artisans',
  deposer: 'Déposer une demande',
  gratuit: 'Gratuit pour les particuliers. Vous payez l’artisan directement, sans commission.',
  besoins: {
    titre: 'De quoi avez-vous besoin ?',
    aide: 'Choisissez un domaine pour commencer votre demande.',
    autre: 'Autre besoin',
  },
  etapes: {
    titre: 'Comment ça marche',
    liste: [
      ['Décrivez votre besoin', 'Quelques lignes et des photos. Cela prend deux minutes.'],
      ['Comparez les offres', 'Les artisans vous répondent avec un prix et une date.'],
      ['Choisissez et suivez', 'Vous acceptez une offre, puis suivez l’intervention en ligne.'],
    ],
  },
  confiance: {
    titre: 'Pourquoi nous faire confiance',
    liste: [
      ['verifie', 'Artisans vérifiés', 'Chaque artisan a une entreprise déclarée et en activité.'],
      ['carte', 'Paiement direct', 'Vous payez l’artisan vous-même, sans commission.'],
      ['cadenas', 'Votre adresse reste privée', 'Seul l’artisan que vous choisissez la reçoit.'],
    ],
    lien: 'En savoir plus sur la sécurité',
  },
  /** Valeurs fixes des petits écrans de « Comment ça marche » : une illustration, pas de vraies données. */
  apercus: {
    demande: {
      question: 'Que faut-il réparer ?',
      reponse: 'Changer la serrure de l’entrée',
      photo: '+ Photo',
    },
    offres: [
      ['Jeudi à 9 h', '95 €'],
      ['Vendredi à 14 h', '110 €'],
      ['Lundi à 10 h', '90 €'],
    ],
    suivi: [
      ['Offre acceptée', true],
      ['Rendez-vous jeudi à 9 h', true],
      ['Travail terminé', true],
      ['Donner votre avis', false],
    ],
  },
  artisans: {
    titre: 'Vous êtes artisan ?',
    texte: 'Recevez des demandes près de chez vous et envoyez vos offres. Inscription gratuite.',
    bouton: 'Créer mon profil artisan',
  },
  /* Accueil d'une personne connectée. */
  titreArtisan: 'Vos prochains chantiers',
  titreAdmin: 'Administration',
  dernieresClient: 'Vos dernières demandes',
  dernieresArtisan: 'Dernières demandes disponibles',
  toutVoir: 'Tout voir',
} as const;

/** Chaque phrase est tenue par le code : les vérifications sont dans docs/decisions/012-promesses-de-securite.md. */
export const securite = {
  titre: 'Sécurité et confiance',
  rubriques: [
    {
      icone: 'verifie',
      titre: 'Artisans vérifiés',
      phrases: [
        'Chaque artisan donne le numéro de son entreprise. Nous le cherchons dans l’annuaire officiel des entreprises : une entreprise fermée est refusée.',
        'Une personne de notre équipe examine ensuite chaque profil. Un artisan ne peut pas faire d’offre avant son accord.',
      ],
    },
    {
      icone: 'carte',
      titre: 'Paiement direct',
      phrases: [
        'Vous payez l’artisan vous-même : le site ne touche pas votre argent et ne prend aucune commission.',
        'Chaque offre indique les moyens de paiement que l’artisan accepte. Demandez-lui une facture.',
        'Le site ne retient pas d’argent et ne rembourse pas : un désaccord sur le prix se règle avec l’artisan.',
      ],
    },
    {
      icone: 'lieu',
      titre: 'Votre adresse reste privée',
      phrases: [
        'Avant votre accord, les artisans voient seulement votre ville et votre code postal.',
        'L’artisan que vous choisissez reçoit votre prénom, votre téléphone et votre adresse. Il ne les voit plus une fois la mission finie.',
      ],
    },
    {
      icone: 'photo',
      titre: 'Vos photos',
      phrases: [
        'Nous retirons les informations de localisation et vérifions que les fichiers ne contiennent rien de dangereux.',
        'Seuls vous et les artisans vérifiés de ce métier peuvent les voir.',
      ],
    },
    {
      icone: 'cadenas',
      titre: 'Vos données',
      phrases: [
        'Depuis « Mon compte », vous pouvez télécharger vos données et supprimer votre compte.',
        'Le site n’a ni publicité ni outil qui suit votre navigation.',
      ],
      lien: { vers: '/confidentialite', texte: 'Lire la page Confidentialité' },
    },
    {
      icone: 'message',
      titre: 'Un problème ?',
      phrases: [
        'Dans une mission, le bouton « Signaler » prévient notre équipe d’un message anormal.',
        'Pour toute autre question, écrivez-nous.',
      ],
      lien: { vers: '/contact', texte: `Contacter ${NOM_APPLICATION}` },
    },
  ],
} as const;
