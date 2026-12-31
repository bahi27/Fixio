import { z } from 'zod';

/** Formes des réponses de l'API. Les types TypeScript en sont déduits, jamais écrits à la main. */

const identifiant = z.number().int();
const centimes = z.number().int();
const date = z.iso.datetime({ offset: true });

export const schemaRole = z.enum(['CLIENT', 'ARTISAN', 'ADMIN']);
export const schemaUrgence = z.enum(['FAIBLE', 'NORMALE', 'URGENTE']);
const statutDemande = z.enum(['BROUILLON', 'PUBLIEE', 'ATTRIBUEE', 'TERMINEE', 'ANNULEE']);
const statutOffre = z.enum(['EN_ATTENTE', 'ACCEPTEE', 'REFUSEE', 'RETIREE', 'EXPIREE']);
const statutMission = z.enum(['PLANIFIEE', 'EN_COURS', 'TERMINEE', 'ANNULEE']);
const statutVerification = z.enum(['EN_ATTENTE', 'VERIFIE', 'REFUSE']);
export const schemaStatutCompte = z.enum(['ACTIF', 'SUSPENDU', 'DESACTIVE']);
const resultatAnnuaire = z.enum(['ACTIF', 'FERME', 'INTROUVABLE', 'NON_CONTROLE']);

export const pageDe = <T extends z.ZodType>(element: T) =>
  z.object({
    elements: z.array(element),
    page: z.number().int(),
    taille: z.number().int(),
    total: z.number().int(),
  });

/** Adresse d'une photo de profil, absente quand la personne n'en a pas mis. */
const photo = z.string().nullable().default(null);

export const schemaUtilisateur = z.object({
  id: identifiant,
  email: z.string(),
  nom: z.string(),
  prenom: z.string(),
  telephone: z.string().nullable(),
  role: schemaRole,
  photo,
});

export const schemaSession = z.object({ utilisateur: schemaUtilisateur });

/** Profil du titulaire : seul lui voit si son adresse est confirmée. */
export const schemaProfil = schemaUtilisateur.extend({ emailConfirme: z.boolean() });
export type Profil = z.infer<typeof schemaProfil>;

export const schemaAdresse = z.object({
  id: identifiant,
  rue: z.string(),
  codePostal: z.string(),
  ville: z.string(),
  pays: z.string(),
  parDefaut: z.boolean(),
});

export const schemaCategorie = z.object({ id: identifiant, nom: z.string() });

/** Ce que le client ou l'artisan écrit quand il choisit le métier Autre. */
const precisionMetier = z.string().nullable().default(null);

export const schemaSpecialite = z.object({
  id: identifiant,
  categorieId: identifiant,
  nom: z.string(),
  /** Métier général d'une catégorie : le seul que client et artisan choisissent. */
  generale: z.boolean().default(false),
});

export const schemaDemande = z.object({
  id: identifiant,
  specialiteId: identifiant,
  precisionMetier,
  codePostal: z.string(),
  ville: z.string(),
  titre: z.string(),
  description: z.string(),
  budgetMinCentimes: centimes.nullable(),
  budgetMaxCentimes: centimes.nullable(),
  urgence: schemaUrgence,
  dateInterventionSouhaitee: date,
  statut: statutDemande,
  creeLe: date,
  masquee: z.boolean().optional(),
});

export const schemaPhoto = z.object({ id: identifiant, nomFichier: z.string() });

export const schemaDemandeArtisan = z.object({
  id: identifiant,
  specialiteId: identifiant,
  precisionMetier,
  titre: z.string(),
  description: z.string(),
  urgence: schemaUrgence,
  dateInterventionSouhaitee: date,
  ville: z.string(),
  codePostal: z.string(),
  statut: statutDemande,
  creeLe: date,
});

export const schemaDemandeArtisanDetail = z.object({
  demande: schemaDemandeArtisan,
  piecesJointes: z.array(schemaPhoto),
});

const offre = z.object({
  id: identifiant,
  prixProposeCentimes: centimes,
  description: z.string().nullable(),
  dureeEstimeeHeures: z.number(),
  dateExpiration: date,
  statut: statutOffre,
  creeLe: date,
});

/** Le client paie l'artisan directement, par l'un des moyens qu'il accepte. */
export const schemaMoyenPaiement = z.enum(['VIREMENT', 'CARTE_SUR_PLACE', 'ESPECES', 'CHEQUE']);
const moyensPaiement = z.array(schemaMoyenPaiement).default([]);

export const schemaOffreRecue = offre.extend({
  artisan: z
    .object({
      nomAffichage: z.string(),
      noteMoyenne: z.number(),
      nombreAvis: z.number().int(),
      tarifHoraireIndicatifCentimes: centimes.nullable(),
      villeIntervention: z.string(),
      moyensPaiement,
      /** Photo de profil : le client la voit parce qu'il a reçu cette offre. */
      photo,
    })
    .nullable(),
});

export const schemaOffreArtisan = offre.extend({ demandeId: identifiant });

export const schemaAcceptation = z.object({ missionId: identifiant });

export const schemaMission = z.object({
  id: identifiant,
  statut: statutMission,
  prixFinalCentimes: centimes,
  ville: z.string(),
  datePlanifiee: date.nullable(),
  dateDebut: date.nullable(),
  dateFin: date.nullable(),
  creeLe: date,
  motifAnnulation: z.string().nullable().optional(),
  /** Paiement direct : ce que le client et l'artisan ont déclaré, une fois la mission terminée. */
  paiementEnvoyeLe: date.nullable().optional(),
  paiementRecuLe: date.nullable().optional(),
});

const adresseMission = z
  .object({ rue: z.string(), codePostal: z.string(), ville: z.string(), pays: z.string() })
  .nullable();

/** Coordonnées nulles une fois la mission close : le serveur ne les envoie plus. */
export const schemaMissionClient = z.object({
  mission: schemaMission,
  titreDemande: z.string(),
  adresse: adresseMission,
  artisanNomAffichage: z.string().nullable(),
  artisanTelephone: z.string().nullable(),
  moyensPaiement,
  artisanPhoto: photo,
});

export const schemaMissionArtisan = z.object({
  mission: schemaMission,
  titreDemande: z.string(),
  adresse: adresseMission,
  clientPrenom: z.string().nullable(),
  clientTelephone: z.string().nullable(),
  clientPhoto: photo,
});

export const schemaProfilArtisan = z.object({
  id: identifiant,
  nomAffichage: z.string(),
  numeroSiret: z.string(),
  villeIntervention: z.string(),
  description: z.string().nullable(),
  disponible: z.boolean(),
  noteMoyenne: z.number(),
  nombreAvis: z.number().int(),
  statutVerification: statutVerification,
  motifRefus: z.string().nullable(),
  specialites: z.array(
    z.object({
      specialiteId: identifiant,
      tarifHoraireIndicatifCentimes: centimes,
      anneesExperience: z.number().int(),
      precisionMetier,
    }),
  ),
  moyensPaiement,
});

/** Un rendez-vous de l'accueil : titre et ville, jamais l'adresse ni le téléphone. */
export const schemaRendezVous = z.object({
  missionId: identifiant,
  datePlanifiee: date.nullable(),
  titreDemande: z.string(),
  ville: z.string(),
  artisanNomAffichage: z.string().nullable(),
});

export const schemaDemandeAccueil = z.object({
  id: identifiant,
  specialiteId: identifiant,
  precisionMetier,
  titre: z.string(),
  statut: statutDemande,
  creeLe: date,
  offresEnAttente: z.number().int(),
  prixMinCentimes: centimes.nullable(),
  artisansEnAttente: z.array(z.object({ nomAffichage: z.string(), photo })),
  mission: z
    .object({
      id: identifiant,
      statut: statutMission,
      datePlanifiee: date.nullable(),
      artisanNomAffichage: z.string().nullable(),
    })
    .nullable(),
});

export const schemaAccueilClient = z.object({
  demandes: z.array(schemaDemandeAccueil),
  prochainRendezVous: schemaRendezVous.nullable(),
});

export const schemaAccueilArtisan = z.object({
  rendezVous: z.array(schemaRendezVous),
  nouvellesDemandes: z.array(schemaDemandeArtisan),
  profilVerifie: z.boolean(),
  aUnMetier: z.boolean(),
});

/** Métiers choisis par un artisan, vus par l'administrateur. */
const metiersChoisis = z
  .array(z.object({ specialiteId: identifiant, precisionMetier }))
  .default([]);

export const schemaArtisanAVerifier = z.object({
  id: identifiant,
  utilisateurId: identifiant,
  nomAffichage: z.string(),
  numeroSiret: z.string(),
  villeIntervention: z.string(),
  description: z.string().nullable(),
  statutVerification: statutVerification,
  resultatAnnuaire: resultatAnnuaire,
  creeLe: date,
  specialites: metiersChoisis,
});

/** Lien à envoyer à l'artisan invité : le serveur ne le redonne jamais. */
export const schemaInvitationEnvoyable = z.object({ lien: z.url(), resultatAnnuaire });

export const schemaInvitation = z.object({
  numeroSiret: z.string(),
  telephone: z.string(),
  nomAffichage: z.string(),
  villeIntervention: z.string(),
  specialiteId: identifiant,
});

export const schemaDocument = z.object({
  id: identifiant,
  nomFichier: z.string(),
  typeMime: z.string(),
  tailleOctets: z.number().int(),
  assurance: z.boolean(),
  envoyeLe: date,
  supprimerApres: date.nullable(),
});

export const schemaCompte = z.object({
  id: identifiant,
  email: z.string(),
  role: schemaRole,
  statut: schemaStatutCompte,
  creeLe: date,
});

/** Fiche d'un compte pour l'administrateur : coordonnées en clair, jamais le mot de passe. */
export const schemaFicheCompte = schemaCompte.extend({
  nom: z.string(),
  prenom: z.string(),
  telephone: z.string().nullable(),
  specialites: metiersChoisis,
});

export const schemaDemandeAdmin = z.object({
  id: identifiant,
  clientId: identifiant,
  specialiteId: identifiant,
  precisionMetier,
  codePostal: z.string(),
  ville: z.string(),
  titre: z.string(),
  description: z.string(),
  budgetMinCentimes: centimes.nullable(),
  budgetMaxCentimes: centimes.nullable(),
  urgence: schemaUrgence,
  statut: statutDemande,
  masquee: z.boolean(),
  creeLe: date,
});

export const schemaOffreAdmin = z.object({
  id: identifiant,
  demandeId: identifiant,
  artisanId: identifiant,
  prixProposeCentimes: centimes,
  description: z.string().nullable(),
  dureeEstimeeHeures: z.number(),
  dateExpiration: date,
  statut: statutOffre,
  creeLe: date,
});

export const schemaEvenementAudit = z.object({
  id: identifiant,
  acteurId: identifiant.nullable(),
  action: z.string(),
  cible: z.string(),
  cibleId: identifiant.nullable(),
  detail: z.string().nullable(),
  adresseIp: z.string().nullable(),
  creeLe: date,
});

export const schemaAvis = z.object({
  id: identifiant,
  note: z.number().int(),
  commentaire: z.string().nullable(),
  creeLe: date,
});

export const schemaAvisDeLaMission = z.object({ avis: schemaAvis.nullable() });

export const schemaAvisAdmin = schemaAvis.extend({
  missionId: identifiant,
  profilArtisanId: identifiant,
  masque: z.boolean(),
});

/** Message vu par un participant : jamais le nom ni l'identifiant de l'autre. */
export const schemaMessage = z.object({
  id: identifiant,
  deMoi: z.boolean(),
  contenu: z.string().nullable(),
  creeLe: date,
  masque: z.boolean(),
  signaleParMoi: z.boolean(),
  /** Supprimé par son auteur : le serveur n'envoie plus son texte. */
  supprime: z.boolean().default(false),
});

export const schemaMessageSignale = z.object({
  id: identifiant,
  missionId: identifiant,
  auteurId: identifiant,
  contenu: z.string().nullable(),
  creeLe: date,
  signaleLe: date.nullable(),
  masque: z.boolean(),
});

const schemaTypeNotification = z.enum([
  'NOUVELLE_DEMANDE',
  'NOUVELLE_OFFRE',
  'OFFRE_ACCEPTEE',
  'NOUVEAU_MESSAGE',
  'MISSION_PLANIFIEE',
  'MISSION_DEMARREE',
  'MISSION_TERMINEE',
  'MISSION_ANNULEE',
  'NOUVEL_AVIS',
]);

/** Les détails sont relus par le serveur à chaque affichage ; absents si on n'y a pas droit. */
export const schemaNotification = z.object({
  id: identifiant,
  type: schemaTypeNotification,
  cibleId: identifiant,
  creeLe: date,
  lue: z.boolean(),
  nom: z.string().nullable().default(null),
  prixCentimes: centimes.nullable().default(null),
  titre: z.string().nullable().default(null),
  extrait: z.string().nullable().default(null),
  date: date.nullable().default(null),
});

export const schemaNonLues = z.object({ nombre: z.number().int() });

export const schemaPreferences = z.object({
  offres: z.boolean(),
  messages: z.boolean(),
  missions: z.boolean(),
});

const statutPaiement = z.enum(['EN_ATTENTE', 'PAYE', 'LIBERE', 'REMBOURSE']);
const statutVersement = z.enum([
  'EN_ATTENTE_COMPTE',
  'EN_COURS',
  'A_RELANCER',
  'EFFECTUE',
  'ANNULE',
]);
const etatCompteVersement = z.enum(['EN_ATTENTE', 'ACTIF', 'RESTREINT']);

/** Paiement vu par un participant : ni référence du prestataire, ni donnée de carte. */
export const schemaPaiement = z.object({
  missionId: identifiant,
  statut: statutPaiement,
  montantCentimes: centimes,
  litige: z.boolean(),
  creeLe: date,
  payeLe: date.nullable(),
  clotureLe: date.nullable(),
});

export const schemaPaiementDeLaMission = z.object({
  enLigne: z.boolean(),
  paiement: schemaPaiement.nullable(),
  /** Versement à l'artisan : null tant que les fonds ne sont pas libérés. */
  versement: statutVersement.nullable(),
  compteArtisanActif: z.boolean(),
});

/** Compte de versement de l'artisan : seulement son état, null avant sa demande. */
export const schemaCompteVersement = z.object({
  enLigne: z.boolean(),
  etat: etatCompteVersement.nullable(),
  etatLe: date.nullable(),
});

export const schemaLienActivation = z.object({ url: z.string() });

export const schemaVersement = z.object({
  missionId: identifiant,
  montantBrutCentimes: centimes,
  commissionCentimes: centimes,
  montantNetCentimes: centimes,
  statut: statutVersement,
  creeLe: date,
  clotureLe: date.nullable(),
});

export const schemaVersementAdmin = schemaVersement.extend({
  id: identifiant,
  paiementId: identifiant,
  profilArtisanId: identifiant,
  transfertExterne: z.string().nullable(),
  tentatives: z.number().int(),
  derniereErreur: z.string().nullable(),
  tenteLe: date.nullable(),
});

export const schemaCompteVersementAdmin = z.object({
  id: identifiant,
  profilArtisanId: identifiant,
  compteExterne: z.string(),
  etat: etatCompteVersement,
  creeLe: date,
  etatLe: date,
});

export const schemaSessionPaiement = z.object({ url: z.string(), payee: z.boolean() });

export const schemaPaiementAdmin = z.object({
  id: identifiant,
  missionId: identifiant,
  clientId: identifiant,
  profilArtisanId: identifiant,
  montantCentimes: centimes,
  statut: statutPaiement,
  sessionExterne: z.string().nullable(),
  paiementExterne: z.string().nullable(),
  creeLe: date,
  payeLe: date.nullable(),
  litigeLe: date.nullable(),
  clotureLe: date.nullable(),
});

/** Argent reçu en trop (second paiement, montant inattendu), rendu au client. */
export const schemaPaiementEnTrop = z.object({
  id: identifiant,
  paiementId: identifiant,
  paiementExterne: z.string(),
  montantCentimes: z.number().int(),
  devise: z.string(),
  motif: z.enum(['SECOND_PAIEMENT', 'MONTANT_INATTENDU']),
  statut: z.enum(['A_REMBOURSER', 'REMBOURSE']),
  tentatives: z.number().int().nonnegative(),
  creeLe: date,
  rembourseLe: date.nullable(),
});

export type Paiement = z.infer<typeof schemaPaiement>;
export type PaiementAdmin = z.infer<typeof schemaPaiementAdmin>;
export type PaiementEnTrop = z.infer<typeof schemaPaiementEnTrop>;
export type PaiementDeLaMission = z.infer<typeof schemaPaiementDeLaMission>;
export type CompteVersement = z.infer<typeof schemaCompteVersement>;
export type CompteVersementAdmin = z.infer<typeof schemaCompteVersementAdmin>;
export type Versement = z.infer<typeof schemaVersement>;
export type VersementAdmin = z.infer<typeof schemaVersementAdmin>;
export type Avis = z.infer<typeof schemaAvis>;
export type AvisAdmin = z.infer<typeof schemaAvisAdmin>;
export type Message = z.infer<typeof schemaMessage>;
export type MessageSignale = z.infer<typeof schemaMessageSignale>;
export type Notification = z.infer<typeof schemaNotification>;
export type Preferences = z.infer<typeof schemaPreferences>;
export type Role = z.infer<typeof schemaRole>;
export type Urgence = z.infer<typeof schemaUrgence>;
export type Utilisateur = z.infer<typeof schemaUtilisateur>;
export type Adresse = z.infer<typeof schemaAdresse>;
export type Categorie = z.infer<typeof schemaCategorie>;
export type Specialite = z.infer<typeof schemaSpecialite>;
export type Demande = z.infer<typeof schemaDemande>;
export type Photo = z.infer<typeof schemaPhoto>;
export type DemandeArtisan = z.infer<typeof schemaDemandeArtisan>;
export type DemandeArtisanDetail = z.infer<typeof schemaDemandeArtisanDetail>;
export type OffreRecue = z.infer<typeof schemaOffreRecue>;
export type MoyenPaiement = z.infer<typeof schemaMoyenPaiement>;
export type OffreArtisan = z.infer<typeof schemaOffreArtisan>;
export type Mission = z.infer<typeof schemaMission>;
export type MissionClient = z.infer<typeof schemaMissionClient>;
export type MissionArtisan = z.infer<typeof schemaMissionArtisan>;
export type ProfilArtisan = z.infer<typeof schemaProfilArtisan>;
export type MetierArtisan = ProfilArtisan['specialites'][number];
export type ArtisanAVerifier = z.infer<typeof schemaArtisanAVerifier>;
export type InvitationEnvoyable = z.infer<typeof schemaInvitationEnvoyable>;
export type Invitation = z.infer<typeof schemaInvitation>;
export type DocumentVerification = z.infer<typeof schemaDocument>;
export type Compte = z.infer<typeof schemaCompte>;
export type MetiersChoisis = z.infer<typeof metiersChoisis>;
export type FicheCompte = z.infer<typeof schemaFicheCompte>;
export type DemandeAdmin = z.infer<typeof schemaDemandeAdmin>;
export type OffreAdmin = z.infer<typeof schemaOffreAdmin>;
export type MissionAdmin = z.infer<typeof schemaMission>;
export type EvenementAudit = z.infer<typeof schemaEvenementAudit>;

/** Une page de résultats. */
export interface Page<T> {
  elements: T[];
  page: number;
  taille: number;
  total: number;
}
export type RendezVous = z.infer<typeof schemaRendezVous>;
export type DemandeAccueil = z.infer<typeof schemaDemandeAccueil>;
