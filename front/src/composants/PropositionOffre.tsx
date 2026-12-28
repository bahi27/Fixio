import { useNavigate } from 'react-router-dom';
import { z } from 'zod';
import { proposerOffre } from '../api/artisan';
import { useSession } from '../auth/session';
import { jourDans } from '../format';
import { euros, heures, texteFacultatif, validiteOffre } from '../regles';
import { textes } from '../textes';
import { ActionFormulaire } from './ActionFormulaire';
import { AjoutTelephone } from './AjoutTelephone';
import { useAnnoncer } from './annonce';
import { Champ, ChampLong } from './Champ';
import { Formulaire } from './Formulaire';
import { useFormulaire } from './useFormulaire';

const { artisan: t } = textes;
const PRIX_MAX_CENTIMES = 10_000_000;

const schema = z.object({
  prixProposeCentimes: euros.refine((prix) => prix <= PRIX_MAX_CENTIMES, {
    error: textes.erreurs.prixMax,
  }),
  dureeEstimeeHeures: heures,
  dateExpiration: validiteOffre,
  description: texteFacultatif(2000),
});

/** Bouton qui ouvre le formulaire de l'offre, puis sa page une fois envoyée. */
export function PropositionOffre({ demandeId }: { demandeId: number }) {
  const { data: utilisateur } = useSession();
  if (utilisateur && !utilisateur.telephone) return <AjoutTelephone utilisateur={utilisateur} />;
  return (
    <ActionFormulaire libelle={t.offreTitre} titre={t.offreTitre}>
      {() => <Saisie demandeId={demandeId} />}
    </ActionFormulaire>
  );
}

function Saisie({ demandeId }: { demandeId: number }) {
  const naviguer = useNavigate();
  const annoncer = useAnnoncer();
  const etat = useFormulaire(schema, async (offre) => {
    const { id } = await proposerOffre(demandeId, offre);
    annoncer(t.offreEnvoyee, { chemin: `/artisan/offres/${id}` });
    await naviguer(`/artisan/offres/${id}`);
  });
  return (
    <Formulaire etat={etat} envoi={t.envoyerOffre}>
      <ChampsOffre />
    </Formulaire>
  );
}

function ChampsOffre() {
  return (
    <>
      <Champ nom="prixProposeCentimes" etiquette={t.prix} aide={t.prixAide} inputMode="decimal" />
      <Champ nom="dureeEstimeeHeures" etiquette={t.duree} aide={t.dureeAide} inputMode="decimal" />
      <Validite />
      <ChampLong
        nom="description"
        etiquette={t.message}
        aide={t.messageAide}
        maxLength={2000}
        facultatif
      />
    </>
  );
}

function Validite() {
  return (
    <Champ
      nom="dateExpiration"
      type="date"
      etiquette={t.expiration}
      aide={t.expirationAide}
      min={jourDans(0)}
      max={jourDans(29)}
      defaultValue={jourDans(14)}
    />
  );
}
