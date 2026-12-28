import { retirerDocument } from '../api/artisan';
import type { DocumentVerification } from '../api/schemas';
import { formaterDate } from '../format';
import { textes } from '../textes';
import { Action } from './Action';

const { documents: t } = textes;

export const FORMATS_ACCEPTES = 'image/jpeg,image/png,application/pdf,.jpg,.jpeg,.png,.pdf';

export function LigneDocument({ document }: { document: DocumentVerification }) {
  return (
    <li className="document">
      <span>{document.nomFichier}</span>
      {document.supprimerApres && (
        <span className="discret">{t.suppression(formaterDate(document.supprimerApres))}</span>
      )}
      <Action
        libelle={t.retirer}
        nomComplet={t.retirerNom(document.nomFichier)}
        apparence="discret"
        action={() => retirerDocument(document.id)}
        reussite={t.retire}
      />
    </li>
  );
}
