import type { OffreRecue } from '../api/schemas';
import { textes } from '../textes';
import { Icone } from './Icone';
import { Note } from './Note';

/** Ce qui aide à choisir : artisan vérifié, note moyenne. */
export function Confiance({ artisan }: { artisan: NonNullable<OffreRecue['artisan']> }) {
  return (
    <>
      <span className="badge-verifie">
        <Icone nom="verifie" />
        {textes.offresRecues.verifie}
      </span>
      <Note moyenne={artisan.noteMoyenne} nombre={artisan.nombreAvis} />
    </>
  );
}
