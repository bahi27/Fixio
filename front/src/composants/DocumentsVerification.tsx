import { useQuery } from '@tanstack/react-query';
import { z } from 'zod';
import { envoyerDocument, lireMesDocuments } from '../api/artisan';
import type { DocumentVerification } from '../api/schemas';
import { documentVerification } from '../regles';
import { textes } from '../textes';
import { EtatVide } from './Liste';
import { Champ } from './Champ';
import { Donnees } from './Donnees';
import { Formulaire } from './Formulaire';
import { FORMATS_ACCEPTES, LigneDocument } from './LigneDocument';
import { useFormulaire } from './useFormulaire';

const { documents: t } = textes;
const NOMBRE_MAX = 3;
const schemaEnvoi = z.object({ fichier: documentVerification });

/** L'attestation d'assurance a sa propre carte et ne compte pas dans les trois. */
const useDocumentsDeVerification = () =>
  useQuery({
    queryKey: ['mes-documents'],
    queryFn: lireMesDocuments,
    select: (documents) => documents.filter(({ assurance }) => !assurance),
  });

/** Documents privés de l'artisan : l'envoi n'est possible que pendant la vérification. */
export function DocumentsVerification({ envoiPossible }: { envoiPossible: boolean }) {
  const requete = useDocumentsDeVerification();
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

function Envoi({ complet }: { complet: boolean }) {
  const etat = useFormulaire(schemaEnvoi, ({ fichier }) => envoyerDocument(fichier));
  if (complet) return <p className="information">{t.complet}</p>;
  return (
    <Formulaire etat={etat} envoi={t.envoyer} apparence="secondaire">
      <Champ nom="fichier" etiquette={t.fichier} type="file" accept={FORMATS_ACCEPTES} />
    </Formulaire>
  );
}
