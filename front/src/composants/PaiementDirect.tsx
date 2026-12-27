import { declarerPaiement } from '../api/missions';
import type { Mission, MoyenPaiement } from '../api/schemas';
import { formaterDate } from '../format';
import { textes } from '../textes';
import { Action } from './Action';

const { paiementDirect: t } = textes;

/** « Virement, chèque » : comment payer l'artisan, directement. */
export const listeMoyens = (moyens: MoyenPaiement[]) =>
  moyens.length === 0 ? t.aucun : moyens.map((moyen) => t.moyens[moyen]).join(', ');

export function MoyensPaiement({ moyens }: { moyens: MoyenPaiement[] }) {
  return (
    <>
      <p>
        <strong>{t.accepte}</strong> {listeMoyens(moyens)}
      </p>
      <p className="discret">{t.consigne}</p>
    </>
  );
}

interface Proprietes {
  cote: 'clients' | 'artisans';
  mission: Mission;
}

/** Simple suivi, sans effet sur la mission ni sur l'avis : chacun déclare sa part, ou l'annule. */
export function DeclarationPaiement({ cote, mission }: Proprietes) {
  const client = cote === 'clients';
  const autre = client ? mission.paiementRecuLe : mission.paiementEnvoyeLe;
  return (
    <>
      {autre && <p>{client ? t.artisanARecu : t.clientAPaye}</p>}
      <MaDeclaration cote={cote} mission={mission} />
    </>
  );
}

const LIBELLES = {
  clients: { declarer: t.jaiPaye, reussite: t.paye, declare: t.payeLe },
  artisans: { declarer: t.recu, reussite: t.recuNote, declare: t.recuLe },
};

function MaDeclaration({ cote, mission }: Proprietes) {
  const mienne = cote === 'clients' ? mission.paiementEnvoyeLe : mission.paiementRecuLe;
  const { declarer, reussite, declare } = LIBELLES[cote];
  const changer = (fait: boolean) => () => declarerPaiement(cote, mission.id, fait);
  return (
    <>
      {mienne && <p>{declare(formaterDate(mienne))}</p>}
      <Action
        libelle={mienne ? t.annuler : declarer}
        apparence="secondaire"
        action={changer(!mienne)}
        reussite={mienne ? t.annule : reussite}
      />
    </>
  );
}
