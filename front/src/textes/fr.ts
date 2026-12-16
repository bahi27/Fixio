import { NOM_APPLICATION } from '../config/marque';

/**
 * Textes de l'accueil et de la page « Sécurité et confiance ». Avant d'écrire une promesse ici,
 * vérifiez dans le code qu'elle est tenue : ni chiffre, ni garantie, ni « 100 % ».
 */

export const accueil = {
  titre: 'Un pro de confiance pour vos réparations',
  accroche:
    'Décrivez votre problème. Recevez des offres d’artisans vérifiés près de chez vous. Choisissez la meilleure.',
  deposer: 'Déposer une demande',
  gratuit: 'Gratuit pour les particuliers. Vous ne payez qu’après avoir choisi une offre.',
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
      ['carte', 'Paiement sécurisé', 'L’artisan est payé quand le travail est terminé.'],
      ['cadenas', 'Votre adresse reste privée', 'Seul l’artisan que vous choisissez la reçoit.'],
    ],
    lien: 'En savoir plus sur la sécurité',
  },
  exemples: {
    titre: 'Exemples de demandes',
    aide: 'Exemples pour illustrer le service.',
    resume: (budget: number, offres: number) => `Budget ${budget} € · ${offres} offres reçues`,
    /** Exemples fixes, écrits à la main : ce ne sont ni de vraies demandes ni des statistiques. */
    liste: [
      { metier: 'Plomberie', titre: 'Fuite sous l’évier de la cuisine', budget: 150, offres: 3 },
      {
        metier: 'Électricité',
        titre: 'Prise de courant qui ne marche plus',
        budget: 80,
        offres: 2,
      },
      {
        metier: 'Serrurerie',
        titre: 'Porte claquée, clés restées à l’intérieur',
        budget: 120,
        offres: 4,
      },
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
      titre: 'Paiement sécurisé',
      phrases: [
        'Vous ne payez qu’après avoir choisi une offre. Quand une mission se paie en ligne, l’artisan reçoit l’argent après la fin du travail, une fois que vous l’avez confirmée.',
        'Vous saisissez votre carte chez notre prestataire de paiement : nous ne voyons jamais son numéro.',
        'En cas de désaccord, notre équipe examine la situation et peut vous rembourser ou payer l’artisan.',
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
