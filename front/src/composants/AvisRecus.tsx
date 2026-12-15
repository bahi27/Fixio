import { useQuery } from '@tanstack/react-query';
import { lireAvisRecus } from '../api/echanges';
import type { Avis } from '../api/schemas';
import { formaterDateCourte } from '../format';
import { textes } from '../textes';
import { Liste } from './Liste';
import { Etoiles } from './Note';
import { usePage } from './parametres';
import { LienVers } from './SuiteListeVide';

const { avis: t } = textes;

/** Avis visibles reçus par l'artisan, sans rien sur le client qui les a donnés. */
export function AvisRecus() {
  const page = usePage();
  const requete = useQuery({ queryKey: ['avis-recus', page], queryFn: () => lireAvisRecus(page) });
  return (
    <section aria-labelledby="titre-avis-recus">
      <h2 id="titre-avis-recus">{t.recusTitre}</h2>
      <Liste
        requete={requete}
        vide={t.recusVide}
        siVide={<LienVers chemin="/artisan/missions" texte={textes.versements.voirMissions} />}
      >
        {(avis) => <Recu avis={avis} />}
      </Liste>
    </section>
  );
}

function Recu({ avis }: { avis: Avis }) {
  return (
    <article className="avis">
      <Etoiles note={avis.note} />
      <span className="discret"> {formaterDateCourte(avis.creeLe)}</span>
      {avis.commentaire && <p className="texte-libre">{avis.commentaire}</p>}
    </article>
  );
}
