import { lireJournal } from '../api/admin';
import type { Filtres as Criteres } from '../api/client';
import type { EvenementAudit } from '../api/schemas';
import { Details } from '../composants/Details';
import { FiltreChoix, FiltreSaisie, Filtres, useListeFiltree } from '../composants/Filtres';
import { Liste } from '../composants/Liste';
import { PageDeSection } from '../composants/PageDeSection';
import { formaterDateHeure, versInstant } from '../format';
import { textes } from '../textes';
import { SuiteAdmin } from '../composants/SuiteListeVide';

const { journal: t } = textes;
const CRITERES = ['action', 'cible', 'cibleId', 'acteurId', 'depuis', 'jusqua'] as const;
const ACTIONS = Object.entries(t.actions);
const CIBLES = Object.entries(t.cibles);

/**
 * Les jours saisis sont ceux de la personne : « jusqu'au » couvre toute la journée. Un jour illisible
 * part tel quel, le serveur le refuse.
 */
export function versPeriode(filtres: Criteres): Criteres {
  const { depuis, jusqua, ...autres } = filtres;
  const periode: Criteres = { ...autres };
  if (depuis) periode.depuis = versInstant(depuis, '00:00') ?? depuis;
  if (jusqua) periode.jusqua = versInstant(jusqua, '23:59:59.999') ?? jusqua;
  return periode;
}

const lire = (filtres: Criteres, page: number) => lireJournal(versPeriode(filtres), page);

export function AdminJournal() {
  const requete = useListeFiltree('journal', CRITERES, lire);
  return (
    <PageDeSection>
      <Filtres>
        <FiltreChoix nom="action" etiquette={t.action} options={ACTIONS} />
        <FiltreChoix nom="cible" etiquette={t.cible} options={CIBLES} />
        <FiltreSaisie nom="cibleId" etiquette={t.numeroCible} type="number" />
        <FiltreSaisie nom="acteurId" etiquette={t.acteur} type="number" />
        <FiltreSaisie nom="depuis" etiquette={t.depuis} type="date" />
        <FiltreSaisie nom="jusqua" etiquette={t.jusqua} type="date" />
      </Filtres>
      <Liste requete={requete} vide={t.vide} siVide={<SuiteAdmin />}>
        {(evenement) => <Evenement evenement={evenement} />}
      </Liste>
    </PageDeSection>
  );
}

function Evenement({ evenement }: { evenement: EvenementAudit }) {
  const cible = `${t.cibles[evenement.cible] ?? evenement.cible} n° ${evenement.cibleId ?? '-'}`;
  return (
    <article className="offre">
      <h2>{t.actions[evenement.action] ?? evenement.action}</h2>
      <Details
        lignes={[
          [t.date, formaterDateHeure(evenement.creeLe)],
          [t.cible, cible],
          [t.acteur, evenement.acteurId === null ? t.systeme : String(evenement.acteurId)],
          [t.adresseIp, evenement.adresseIp ?? '-'],
          [t.detail, evenement.detail ?? '-'],
        ]}
      />
    </article>
  );
}
