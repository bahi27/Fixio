import { useQuery } from '@tanstack/react-query';
import { z } from 'zod';
import { donnerAvis, lireAvisDeLaMission } from '../api/echanges';
import type { Avis } from '../api/schemas';
import { choix, texteFacultatif } from '../regles';
import { textes } from '../textes';
import { useAnnoncer } from './annonce';
import { ChampListe, ChampLong } from './Champ';
import { Donnees } from './Donnees';
import { Formulaire } from './Formulaire';
import { Etoiles } from './Note';
import { useFormulaire } from './useFormulaire';

const { avis: t } = textes;

/** De 5 à 1 : la meilleure note est proposée d'abord. */
const OPTIONS = t.notes.map((libelle, rang) => (
  <option key={libelle} value={5 - rang}>
    {libelle}
  </option>
));

const schemaAvis = z.object({ note: choix, commentaire: texteFacultatif(500) });

/** Après une mission terminée, le client note l'artisan une fois ; ensuite il relit son avis. */
export function AvisMission({ missionId }: { missionId: number }) {
  const requete = useQuery({
    queryKey: ['avis-mission', missionId],
    queryFn: () => lireAvisDeLaMission(missionId),
  });
  return (
    <section aria-labelledby="titre-avis">
      <h2 id="titre-avis">{t.titre}</h2>
      <Donnees requete={requete}>
        {({ avis }) => (avis ? <AvisDonne avis={avis} /> : <Depot missionId={missionId} />)}
      </Donnees>
    </section>
  );
}

function AvisDonne({ avis }: { avis: Avis }) {
  return (
    <div className="avis">
      <Etoiles note={avis.note} />
      <p>{t.votreNote(avis.note)}</p>
      {avis.commentaire && <p className="texte-libre">{avis.commentaire}</p>}
    </div>
  );
}

function Depot({ missionId }: { missionId: number }) {
  const annoncer = useAnnoncer();
  const etat = useFormulaire(schemaAvis, async ({ note, commentaire }) => {
    await donnerAvis(missionId, note, commentaire ?? '');
    annoncer(t.publie);
  });
  return (
    <>
      <p className="discret">{t.aide}</p>
      <Formulaire etat={etat} envoi={t.envoyer} apparence="secondaire">
        <ChampsAvis />
      </Formulaire>
    </>
  );
}

function ChampsAvis() {
  return (
    <>
      <ChampListe nom="note" etiquette={t.champNote} aide={t.champNoteAide}>
        {OPTIONS}
      </ChampListe>
      <ChampLong
        nom="commentaire"
        etiquette={t.commentaire}
        aide={t.commentaireAide}
        maxLength={500}
        rows={3}
        facultatif
      />
    </>
  );
}
