import { useQuery } from '@tanstack/react-query';
import { z } from 'zod';
import { envoyerDocument, lireMesDocuments, retirerDocument } from '../api/artisan';
import type { DocumentVerification } from '../api/schemas';
import { formaterDate } from '../format';
import { documentVerification } from '../regles';
import { textes } from '../textes';
import { EtatVide } from './Liste';
import { Action } from './Action';
import { Champ } from './Champ';
import { Donnees } from './Donnees';
import { Formulaire } from './Formulaire';
import { useFormulaire } from './useFormulaire';

const { documents: t } = textes;
const NOMBRE_MAX = 3;
const schemaEnvoi = z.object({ fichier: documentVerification });

/** Documents privés de l'artisan : l'envoi n'est possible que pendant la vérification. */
export function DocumentsVerification({ envoiPossible }: { envoiPossible: boolean }) {
  const requete = useQuery({ queryKey: ['mes-documents'], queryFn: lireMesDocuments });
  return (
    <section>
      <h2>{t.titre}</h2>
      <p className="discret">{t.aide}</p>
      <Donnees requete={requete}>
        {(documents) => (
          <>
            <ListeDocuments documents={documents} />
            {envoiPossible && <Envoi complet={documents.length >= NOMBRE_MAX} />}
          </>
        )}
      </Donnees>
    </section>
  );
}

function ListeDocuments({ documents }: { documents: DocumentVerification[] }) {
  if (documents.length === 0) return <EtatVide texte={t.vide} />;
  return (
    <ul className="pile">
      {documents.map((document) => (
        <LigneDocument key={document.id} document={document} />
      ))}
    </ul>
  );
}

function LigneDocument({ document }: { document: DocumentVerification }) {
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

function Envoi({ complet }: { complet: boolean }) {
  const etat = useFormulaire(schemaEnvoi, ({ fichier }) => envoyerDocument(fichier));
  if (complet) return <p className="information">{t.complet}</p>;
  return (
    <Formulaire etat={etat} envoi={t.envoyer} apparence="secondaire">
      <Champ
        nom="fichier"
        etiquette={t.fichier}
        type="file"
        accept="image/jpeg,image/png,application/pdf,.jpg,.jpeg,.png,.pdf"
      />
    </Formulaire>
  );
}
