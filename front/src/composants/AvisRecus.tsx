import { useQuery } from '@tanstack/react-query';
import { lireAvisRecus } from '../api/echanges';
import { formaterDateCourte } from '../format';
import { textes } from '../textes';
import { Liste } from './Liste';
import { Etoiles } from './Note';
import { usePage } from './parametres';

const { avis: t } = textes;

/** Avis visibles reçus par l'artisan, sans rien sur le client qui les a donnés. */
export function AvisRecus() {
  const page = usePage();
  const requete = useQuery({ queryKey: ['avis-recus', page], queryFn: () => lireAvisRecus(page) });
  return (
    <section aria-labelledby="titre-avis-recus">
      <h2 id="titre-avis-recus">{t.recusTitre}</h2>
      <Liste requete={requete} vide={t.recusVide}>
        {(avis) => (
          <article className="avis">
            <Etoiles note={avis.note} />
            <span className="discret"> {formaterDateCourte(avis.creeLe)}</span>
            {avis.commentaire && <p className="texte-libre">{avis.commentaire}</p>}
          </article>
        )}
      </Liste>
    </section>
  );
}
