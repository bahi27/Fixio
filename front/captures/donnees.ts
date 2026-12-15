import { expect } from '@playwright/test';
import type { APIRequestContext, Browser } from '@playwright/test';

/**
 * Jeu de données des captures d'écran, créé une seule fois sur une base de développement jetable.
 * Tout passe par l'API : les captures ne dépendent d'aucun libellé de l'interface.
 */

export const MOT_DE_PASSE = 'quatre mots faciles a retenir';
export const COMPTES = {
  client: 'capture-camille@exemple.fr',
  artisan: 'capture-alex@exemple.fr',
  autreArtisan: 'capture-lea@exemple.fr',
  nouvelArtisan: 'capture-sami@exemple.fr',
};

export interface Etat {
  demandeAvecOffres: number;
  demandeBrouillon: number;
  demandeDisponible: number;
  mission: number;
  missionTerminee: number;
  /** Mission dont la fin est confirmée : l'artisan y a un versement. */
  missionVersee: number;
  offreRecue: number;
  offreEnvoyee: number;
  artisanAVerifier: number;
  compte: number;
  paiement: number;
}

type Api = APIRequestContext;
/** Une série d'adresses par lancement : le serveur limite les connexions par adresse. */
const SERIE = 10 + Math.floor(Math.random() * 240);
const ip = (n: number) => ({ 'X-Forwarded-For': `198.18.${SERIE}.${n}` });

async function json<T>(reponse: Awaited<ReturnType<Api['get']>>): Promise<T> {
  expect(reponse.ok(), `${reponse.url()} : ${reponse.status()} ${await reponse.text()}`).toBe(true);
  return (await reponse.json()) as T;
}

/** Ouvre une session « outil » (jeton Bearer) ; crée le compte s'il n'existe pas. */
async function session(api: Api, email: string, role: string, prenom: string, n: number) {
  const connexion = () =>
    api.post('/api/auth/connexion', { data: { email, motDePasse: MOT_DE_PASSE }, headers: ip(n) });
  let reponse = await connexion();
  if (!reponse.ok()) {
    const corps = { email, motDePasse: MOT_DE_PASSE, nom: 'Martin', prenom, role };
    await json(
      await api.post('/api/auth/inscription', {
        data: { ...corps, telephone: '0601020304' },
        headers: ip(n),
      }),
    );
    reponse = await connexion();
  }
  const { jeton } = await json<{ jeton: string }>(reponse);
  return { Authorization: `Bearer ${jeton}`, ...ip(n) };
}

const jour = (dans: number) => new Date(Date.now() + dans * 86_400_000).toISOString();

export async function preparer(
  api: Api,
  navigateur: Browser,
  admin: [string, string],
): Promise<Etat> {
  const client = await session(api, COMPTES.client, 'CLIENT', 'Camille', 1);
  const existantes = await json<{ elements: { id: number; statut: string }[] }>(
    await api.get('/api/clients/moi/demandes?taille=50', { headers: client }),
  );
  if (existantes.elements.length === 0) await creerTout(api, navigateur, admin, client);
  return relire(api, client, admin);
}

async function creerTout(
  api: Api,
  navigateur: Browser,
  admin: [string, string],
  client: Record<string, string>,
) {
  const alex = await artisan(
    api,
    COMPTES.artisan,
    'Alex',
    'Plomberie Rhône Express',
    [1, 2, 3, 4, 5, 10],
    2,
  );
  const lea = await artisan(api, COMPTES.autreArtisan, 'Léa', 'Léa Martin Dépannage', [4, 2, 7], 3);
  await artisan(api, COMPTES.nouvelArtisan, 'Sami', 'Sami Électricité Générale', [5, 6, 7], 4);
  await verifier(api, admin, ['Plomberie Rhône Express', 'Léa Martin Dépannage']);
  const photos = await creerPhotos(navigateur);
  const adresse = await json<{ id: number }>(
    await api.post('/api/utilisateurs/moi/adresses', {
      headers: client,
      data: {
        rue: '12 rue Mercière',
        codePostal: '69002',
        ville: 'Lyon',
        pays: 'France',
        parDefaut: true,
      },
    }),
  );
  const creer = demandeur(api, client, adresse.id);
  const fuite = await creer(4, 'Fuite sous l’évier de la cuisine', 9000, 20000, 'URGENTE', [
    photos.evier,
  ]);
  await creer(5, 'Remplacer un tableau électrique ancien', 60000, 120000, 'NORMALE', [
    photos.tableau,
  ]);
  const chauffeEau = await creer(
    1,
    'Chauffe-eau de 200 litres qui ne chauffe plus',
    30000,
    90000,
    'NORMALE',
    [],
  );
  await creer(10, 'Porte d’entrée claquée, clés à l’intérieur', 8000, 15000, 'URGENTE', []);
  const douche = await creer(2, 'Évacuation de douche bouchée', 6000, 12000, 'NORMALE', []);
  await creer(11, 'Poncer et vitrifier le parquet du salon', 80000, 150000, 'FAIBLE', [], false);
  await offre(
    api,
    alex,
    fuite,
    14500,
    2,
    'Déplacement, joint et siphon neufs compris. Intervention possible dès demain matin.',
  );
  await offre(api, lea, fuite, 12000, 1.5, 'Recherche de fuite et réparation.');
  const offreMission = await offre(
    api,
    alex,
    chauffeEau,
    68000,
    4,
    'Dépose de l’ancien ballon, pose et mise en service.',
  );
  const missionId = await planifier(api, client, alex, chauffeEau, offreMission);
  await json(
    await api.post(`/api/artisans/moi/missions/${missionId}/messages`, {
      headers: alex,
      data: { contenu: 'Bonjour, je passerai avec un ballon de remplacement.' },
    }),
  );
  const offreDouche = await offre(api, alex, douche, 9000, 1, 'Débouchage, déplacement compris.');
  const robinet = await creer(1, 'Robinet de cuisine qui goutte', 4000, 9000, 'FAIBLE', []);
  const offreRobinet = await offre(api, alex, robinet, 7500, 1, 'Cartouche neuve comprise.');
  const versee = await planifier(api, client, alex, robinet, offreRobinet);
  for (const id of [versee, await planifier(api, client, alex, douche, offreDouche)]) {
    for (const etape of ['demarrage', 'fin']) {
      await json(await api.post(`/api/artisans/moi/missions/${id}/${etape}`, { headers: alex }));
    }
  }
  await json(
    await api.post(`/api/clients/moi/missions/${versee}/paiement/fin`, { headers: client }),
  );
}

/** Offre acceptée, date fixée et mission payée (paiement simulé en dev). */
async function planifier(
  api: Api,
  client: Record<string, string>,
  artisan: Record<string, string>,
  demandeId: number,
  offreId: number,
) {
  const { missionId } = await json<{ missionId: number }>(
    await api.post(`/api/clients/moi/demandes/${demandeId}/offres/${offreId}/acceptation`, {
      headers: client,
    }),
  );
  await json(
    await api.put(`/api/artisans/moi/missions/${missionId}/planification`, {
      headers: artisan,
      data: { datePlanifiee: jour(3) },
    }),
  );
  await json(
    await api.post(`/api/clients/moi/missions/${missionId}/paiement`, { headers: client }),
  );
  return missionId;
}

async function artisan(
  api: Api,
  email: string,
  prenom: string,
  nom: string,
  metiers: number[],
  n: number,
) {
  const entetes = await session(api, email, 'ARTISAN', prenom, n);
  const profil = {
    nomAffichage: nom,
    numeroSiret: siret(n),
    villeIntervention: 'Lyon',
    description: 'Artisan installé à Lyon depuis 12 ans. Devis gratuit.',
  };
  await json(await api.post('/api/artisans/moi/profil', { headers: entetes, data: profil }));
  const specialites = metiers.map((specialiteId, rang) => ({
    specialiteId,
    tarifHoraireIndicatifCentimes: 4500 + rang * 500,
    anneesExperience: 12 - rang,
  }));
  await json(
    await api.put('/api/artisans/moi/profil/specialites', {
      headers: entetes,
      data: { specialites },
    }),
  );
  return entetes;
}

async function verifier(api: Api, admin: [string, string], noms: string[]) {
  const entetes = await sessionAdmin(api, admin);
  const liste = await json<{ elements: { id: number; nomAffichage: string }[] }>(
    await api.get('/api/admin/artisans?statut=EN_ATTENTE&taille=50', { headers: entetes }),
  );
  for (const { id } of liste.elements.filter((a) => noms.includes(a.nomAffichage))) {
    await json(
      await api.put(`/api/admin/artisans/${id}/verification`, {
        headers: entetes,
        data: { statut: 'VERIFIE' },
      }),
    );
  }
}

function demandeur(api: Api, entetes: Record<string, string>, adresseId: number) {
  return async (
    specialiteId: number,
    titre: string,
    min: number,
    max: number,
    urgence: string,
    photos: Buffer[],
    publier = true,
  ) => {
    const description = `${titre}. Merci de préciser vos disponibilités et ce que comprend le prix.`;
    const corps = {
      specialiteId,
      adresseId,
      titre,
      description,
      budgetMinCentimes: min,
      budgetMaxCentimes: max,
      urgence,
      dateInterventionSouhaitee: jour(6),
    };
    const { id } = await json<{ id: number }>(
      await api.post('/api/clients/moi/demandes', { headers: entetes, data: corps }),
    );
    for (const buffer of photos) {
      const fichier = { name: 'photo.jpg', mimeType: 'image/jpeg', buffer };
      await json(
        await api.post(`/api/clients/moi/demandes/${id}/pieces-jointes`, {
          headers: entetes,
          multipart: { fichier },
        }),
      );
    }
    if (publier)
      await json(
        await api.post(`/api/clients/moi/demandes/${id}/publication`, { headers: entetes }),
      );
    return id;
  };
}

async function offre(
  api: Api,
  entetes: Record<string, string>,
  demandeId: number,
  prix: number,
  heures: number,
  description: string,
) {
  const corps = {
    prixProposeCentimes: prix,
    dureeEstimeeHeures: heures,
    dateExpiration: jour(14),
    description,
  };
  const { id } = await json<{ id: number }>(
    await api.post(`/api/artisans/moi/demandes/${demandeId}/offres`, {
      headers: entetes,
      data: corps,
    }),
  );
  return id;
}

interface Ligne {
  id: number;
  statut: string;
  titre: string;
  nomAffichage: string;
  emailMasque: string;
  missionId: number;
}

/** Retrouve chaque élément par l'API, que les données viennent d'être créées ou non. */
async function relire(
  api: Api,
  client: Record<string, string>,
  admin: [string, string],
): Promise<Etat> {
  const alex = await session(api, COMPTES.artisan, 'ARTISAN', 'Alex', 2);
  const lire = async (chemin: string, headers: Record<string, string>) =>
    (await json<{ elements: Ligne[] }>(await api.get(chemin, { headers }))).elements;
  const demandes = await lire('/api/clients/moi/demandes?taille=50', client);
  const missions = await lire('/api/clients/moi/missions?taille=50', client);
  const id = (debut: string) => demandes.find((d) => d.titre.startsWith(debut))?.id ?? 0;
  const demandeAvecOffres = id('Fuite');
  const [versement] = await lire('/api/artisans/moi/versements', alex);
  const missionVersee = versement?.missionId ?? 0;
  const offres = `/api/clients/moi/demandes/${demandeAvecOffres}/offres`;
  const terminees = missions.filter((m) => m.statut === 'TERMINEE' && m.id !== missionVersee);
  return {
    demandeAvecOffres,
    demandeBrouillon: id('Poncer'),
    demandeDisponible: id('Remplacer'),
    mission: missions.find((m) => m.statut === 'PLANIFIEE')?.id ?? 0,
    missionTerminee: terminees[0]?.id ?? 0,
    missionVersee,
    offreRecue: (await lire(offres, client))[0]?.id ?? 0,
    offreEnvoyee: (await lire('/api/artisans/moi/offres?statut=EN_ATTENTE', alex))[0]?.id ?? 0,
    ...(await relireAdmin(api, admin)),
  };
}

async function relireAdmin(api: Api, admin: [string, string]) {
  const entetes = await sessionAdmin(api, admin);
  const premier = async (chemin: string, choix: (ligne: Ligne) => boolean = () => true) => {
    const reponse = await api.get(`/api/admin/${chemin}`, { headers: entetes });
    return (await json<{ elements: Ligne[] }>(reponse)).elements.find(choix)?.id ?? 0;
  };
  return {
    artisanAVerifier: await premier('artisans?statut=EN_ATTENTE&taille=50', (a) =>
      a.nomAffichage.startsWith('Sami'),
    ),
    compte: await premier(`utilisateurs?email=${encodeURIComponent(COMPTES.client)}`),
    paiement: await premier('paiements?statut=PAYE'),
  };
}

async function sessionAdmin(api: Api, [email, motDePasse]: [string, string]) {
  const connexion = await api.post('/api/auth/connexion', {
    data: { email, motDePasse },
    headers: ip(9),
  });
  const { jeton } = await json<{ jeton: string }>(connexion);
  return { Authorization: `Bearer ${jeton}`, ...ip(9) };
}

/** SIRET fictif dont la clé de Luhn est juste, propre à chaque compte. */
function siret(graine: number): string {
  const debut = Array.from({ length: 13 }, (_, rang) => (graine * (rang + 1)) % 10);
  const somme = debut.reduce((total, chiffre, rang) => {
    const double = rang % 2 === 0 ? chiffre * 2 : chiffre;
    return total + (double > 9 ? double - 9 : double);
  }, 0);
  return [...debut, (10 - (somme % 10)) % 10].join('');
}

/** Photos dessinées en CSS puis photographiées : aucune image externe. */
async function creerPhotos(navigateur: Browser) {
  const page = await navigateur.newPage({ viewport: { width: 800, height: 600 } });
  const prendre = async (corps: string) => {
    await page.setContent(
      `<body style="margin:0;width:800px;height:600px;overflow:hidden">${corps}</body>`,
    );
    return page.screenshot({ type: 'jpeg', quality: 80 });
  };
  const evier = await prendre(
    `<div style="height:100%;background:linear-gradient(#dfe7ee 0 55%,#8d6e55 55%)">
      <div style="position:absolute;left:120px;top:240px;width:560px;height:90px;background:#c9d1d8;border-radius:12px"></div>
      <div style="position:absolute;left:380px;top:330px;width:40px;height:160px;background:#9aa4ad"></div>
      <div style="position:absolute;left:330px;top:470px;width:140px;height:40px;border-radius:50%;background:#5b8fc7;opacity:.7"></div></div>`,
  );
  const tableau = await prendre(
    `<div style="height:100%;background:#e9e4dc;display:grid;place-items:center">
      <div style="width:420px;height:440px;background:#f7f7f7;border:14px solid #cfcfcf;display:grid;grid-template-columns:repeat(6,1fr);gap:10px;padding:30px">
      ${'<div style="background:#2f2f2f;border-radius:4px"></div>'.repeat(18)}</div></div>`,
  );
  await page.close();
  return { evier, tableau };
}
