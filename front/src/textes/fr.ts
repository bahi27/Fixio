import { NOM_APPLICATION } from '../config/marque';

/**
 * Textes de l'accueil et de la page « Sécurité et confiance ». Avant d'écrire une promesse ici,
 * vérifiez dans le code qu'elle est tenue : ni chiffre, ni garantie, ni « 100 % ».
 */

export const accueil = {
  titre: 'Une panne ? Un artisan près de chez vous.',
  /** Le même titre, coupé comme sur la maquette. */
  titreLignes: ['Une panne ?', 'Un artisan près de chez vous.'],
  accroche:
    'Racontez votre problème. Des artisans vérifiés vous répondent avec un prix. Vous choisissez.',
  illustration: 'Une maison en coupe où travaillent plusieurs artisans',
  deposer: 'Déposer une demande',
  decrire: 'Décrire mon problème',
  gratuit: 'Gratuit, sans commission, sans engagement',
  besoins: {
    titre: 'Quel est votre problème ?',
    autre: 'Autre besoin',
    autreExemples: 'Dites-nous tout',
  },
  etapes: {
    titre: 'Comment ça marche',
    liste: [
      ['Vous racontez', 'Quelques mots et une photo suffisent.'],
      ['Vous comparez', 'Chaque artisan donne son prix.'],
      ['Il vient chez vous', 'Vous payez l’artisan directement.'],
    ],
  },
  confiance: {
    titre: 'Vous savez à qui vous ouvrez',
    liste: [
      ['verifie', 'Artisans vérifiés', 'Leur entreprise est déclarée et en activité.'],
      ['lieu', 'Votre adresse reste privée', 'Seul l’artisan que vous choisissez la reçoit.'],
      ['etoile', 'De vrais avis', 'Seuls les clients d’un artisan peuvent le noter.'],
    ],
    lien: 'En savoir plus sur la sécurité',
  },
  /** Chaque réponse est tenue par le code : paiement direct, aucune obligation, urgence visible. */
  questions: {
    titre: 'Questions fréquentes',
    liste: [
      [
        'Combien ça coûte ?',
        `Rien pour vous sur ${NOM_APPLICATION}. Vous payez seulement l’artisan, au prix convenu.`,
      ],
      [
        'Suis-je obligé de choisir une offre ?',
        'Non. Si aucune offre ne vous convient, vous ne choisissez personne et vous ne payez rien.',
      ],
      [
        'Je suis locataire, je peux demander ?',
        'Oui. Pour de gros travaux, demandez d’abord l’accord de votre propriétaire.',
      ],
      [
        'Et si mon problème est urgent ?',
        'Choisissez « Urgent » dans votre demande : les artisans le voient tout de suite.',
      ],
    ],
  },
  /** Petits dessins de « Comment ça marche » : une illustration, jamais de vraies personnes ni de notes. */
  apercus: {
    citation: '« L’eau coule dès que j’ouvre le robinet. »',
    prix: ['120 €', '135 €'],
    passage: 'Il passe vendredi',
    heure: '11 h, chez vous',
  },
  artisans: {
    titre: 'Vous êtes artisan ?',
    texte: 'Recevez des demandes près de chez vous. Gratuit et sans commission.',
    bouton: 'Créer mon profil',
  },
  titreAdmin: 'Administration',
  /** Accueil d'une personne connectée : seulement ses vraies données, une information absente est masquée. */
  connecte: {
    bonjour: (prenom: string) => `Bonjour ${prenom}`,
    reponses: (nombre: number) =>
      nombre === 1 ? '1 artisan vous a répondu' : `${nombre} artisans vous ont répondu`,
    aPartirDe: (titre: string, prix: string) => `${titre} · à partir de ${prix}`,
    comparer: 'Comparer et choisir',
    prochainRendezVous: 'Prochain rendez-vous',
    heureAvec: (heure: string, nom: string) => `${heure}, avec ${nom}`,
    ecrire: (nom: string) => `Écrire à ${nom}`,
    voirDetail: 'Voir le détail',
    toutesDemandes: 'Toutes vos demandes',
    voirToutes: 'Voir toutes vos demandes',
    aucuneDemande:
      'Vous n’avez pas encore de demande. Décrivez votre problème : les artisans vous répondent avec un prix.',
    deposee: (quand: string) => `Déposée ${quand}`,
    avec: (nom: string) => `Avec ${nom}`,
    etats: {
      reponses: (nombre: number) => (nombre === 1 ? '1 réponse' : `${nombre} réponses`),
      attente: 'En attente de réponses',
      brouillon: 'Brouillon',
      choisi: 'Artisan choisi',
      rendezVous: 'Rendez-vous pris',
      enCours: 'Travaux en cours',
      terminee: 'Terminée',
      annulee: 'Annulée',
    },
    artisan: {
      titre: 'Vos prochains rendez-vous',
      aucunRendezVous: 'Aucun rendez-vous à venir.',
      aFixer: 'Date à fixer',
      voirMission: 'Voir la mission',
      nouvelles: 'Nouvelles demandes près de chez vous',
      voirToutes: 'Voir toutes les demandes',
      sansMetier: 'Ajoutez au moins un métier à votre profil pour voir des demandes.',
      ajouterMetier: 'Ajouter un métier',
      aucuneDemande: 'Aucune nouvelle demande dans vos métiers pour le moment.',
    },
  },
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
