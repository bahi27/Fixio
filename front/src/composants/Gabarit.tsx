import { Outlet } from 'react-router-dom';
import { textes } from '../textes';
import { EnTete } from './EnTete';
import { ZoneAnnonce } from './ZoneAnnonce';

/** Structure commune : lien d'évitement, en-tête, contenu. */
export function Gabarit() {
  return (
    <>
      <a href="#contenu" className="evitement" onClick={allerAuContenu}>
        {textes.commun.allerAuContenu}
      </a>
      <EnTete />
      <main id="contenu" tabIndex={-1} className="largeur">
        <ZoneAnnonce>
          <Outlet />
        </ZoneAnnonce>
      </main>
    </>
  );
}

/** Déplace le focus sans ajouter d'étape à l'historique. */
function allerAuContenu(evenement: React.MouseEvent): void {
  evenement.preventDefault();
  document.getElementById('contenu')?.focus();
}
