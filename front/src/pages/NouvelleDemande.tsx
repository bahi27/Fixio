import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { lireAdresses } from '../api/compte';
import { creerDepuisSaisie } from '../api/creationDemande';
import type { AdressesCreees, Resultat } from '../api/creationDemande';
import { ErreurApi } from '../api/erreurs';
import type { Utilisateur } from '../api/schemas';
import { useSession } from '../auth/session';
import { Action } from '../composants/Action';
import { useAnnoncer } from '../composants/annonce';
import { Donnees } from '../composants/Donnees';
import { FormulaireDemande } from '../composants/FormulaireDemande';
import type { SaisieDemande } from '../composants/FormulaireDemande';
import { Page } from '../composants/Page';
import { textes } from '../textes';
import { CompteDemande } from './CompteDemande';

const { nouvelleDemande: t } = textes;

export function NouvelleDemande() {
  const session = useSession();
  return (
    <Page titre={t.titre} classe="page-etroite">
      <Donnees requete={session}>{(utilisateur) => <Parcours utilisateur={utilisateur} />}</Donnees>
    </Page>
  );
}

/** Un visiteur décrit d'abord son problème ; sa saisie attend ici pendant qu'il ouvre son compte. */
function Parcours({ utilisateur }: { utilisateur: Utilisateur | null }) {
  const [saisie, setSaisie] = useState<SaisieDemande | null>(null);
  if (!utilisateur && !saisie) return <FormulaireVisiteur garder={setSaisie} />;
  if (!utilisateur) return <CompteDemande />;
  if (utilisateur.role !== 'CLIENT') return <p className="information">{t.compteClient}</p>;
  if (saisie) return <DemandePrete saisie={saisie} />;
  return <FormulaireClient garder={setSaisie} />;
}

interface Garder {
  garder: (saisie: SaisieDemande) => void;
}

const FormulaireVisiteur = ({ garder }: Garder) => (
  <FormulaireDemande
    adresses={[]}
    envoyer={(saisie) => Promise.resolve(garder(saisie))}
    envoi={textes.commun.continuer}
    suite={t.suiteCompte}
  />
);

function FormulaireClient({ garder }: Garder) {
  const adresses = useQuery({ queryKey: ['adresses'], queryFn: lireAdresses });
  const creer = useCreation();
  const envoyer = (saisie: SaisieDemande) =>
    creer(saisie).catch((erreur: unknown) => {
      // Session expirée pendant la saisie : elle est gardée le temps de se reconnecter.
      if (erreur instanceof ErreurApi && erreur.statut === 401) garder(saisie);
      throw erreur;
    });
  return (
    <Donnees requete={adresses}>
      {(liste) => <FormulaireDemande adresses={liste} envoyer={envoyer} envoi={t.envoyer} />}
    </Donnees>
  );
}

function DemandePrete({ saisie }: { saisie: SaisieDemande }) {
  const creer = useCreation();
  return (
    <>
      <h2>{t.prete}</h2>
      <p>{saisie.titre}</p>
      <div className="actions">
        <Action libelle={t.envoyer} action={() => creer(saisie)} />
        <Action libelle={t.garder} apparence="secondaire" action={() => creer(saisie, false)} />
      </div>
    </>
  );
}

function useCreation() {
  const naviguer = useNavigate();
  const annoncer = useAnnoncer();
  const [creees] = useState<AdressesCreees>(() => new Map());
  return async ({ photos: choisies, ...valeurs }: SaisieDemande, publier = true) => {
    const { adresse, besoin: saisi } = separer(valeurs);
    const saisie = { besoin: saisi, adresse, photos: choisies };
    const resultat = await creerDepuisSaisie(saisie, creees, publier);
    annoncer(bilan(resultat, publier), { chemin: `/demandes/${resultat.id}` });
    await naviguer(`/demandes/${resultat.id}`);
  };
}

/** Sépare l'adresse, connue ou saisie, du reste de la demande. */
function separer(valeurs: Omit<SaisieDemande, 'photos'>) {
  const lues = valeurs as SaisieDemande;
  if ('adresseId' in lues) {
    const { adresseId, ...reste } = lues;
    return { adresse: adresseId, besoin: avecBudget(reste) };
  }
  const { rue, codePostal, ville, ...reste } = lues;
  return { adresse: { rue, codePostal, ville }, besoin: avecBudget(reste) };
}

/** Le serveur garde une fourchette : un seul budget en donne les deux bornes. */
function avecBudget<T extends { budgetCentimes: number | null }>({ budgetCentimes, ...reste }: T) {
  return { ...reste, budgetMinCentimes: budgetCentimes, budgetMaxCentimes: budgetCentimes };
}

function bilan({ publiee, photosRefusees }: Resultat, publier: boolean): string {
  if (publiee) return textes.demandes.publiee;
  if (photosRefusees.length > 0) return t.photosRefusees(photosRefusees.join(', '));
  return publier ? t.publicationImpossible : t.brouillonGarde;
}
