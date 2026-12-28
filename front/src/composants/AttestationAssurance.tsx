import { useMutation, useQuery } from '@tanstack/react-query';
import { envoyerAttestation, lireMesDocuments } from '../api/artisan';
import { ErreurApi, messageDe } from '../api/erreurs';
import type { DocumentVerification } from '../api/schemas';
import { documentVerification } from '../regles';
import { textes } from '../textes';
import { useAnnoncer } from './annonce';
import { ChoixFichier } from './ChoixFichier';
import { FORMATS_ACCEPTES, LigneDocument } from './LigneDocument';

const { attestation: t } = textes;

interface Proprietes {
  /** Un seul bouton principal par page : la vérification passe avant l'attestation. */
  principale: boolean;
}

/** L'attestation manque : on la demande. Elle est là : on peut la remplacer ou la retirer. */
export function AttestationAssurance({ principale }: Proprietes) {
  const { data: documents } = useQuery({ queryKey: ['mes-documents'], queryFn: lireMesDocuments });
  if (!documents) return null;
  const presente = documents.find(({ assurance }) => assurance);
  return presente ? <Presente document={presente} /> : <Manquante principale={principale} />;
}

const Manquante = ({ principale }: Proprietes) => (
  <section aria-labelledby="titre-attestation" className="carte carte-manque">
    <h2 id="titre-attestation">{t.manque}</h2>
    <p>{t.aide}</p>
    <Envoi
      libelle={t.ajouter}
      className={`bouton bouton-large bouton-${principale ? 'principal' : 'secondaire'}`}
    />
  </section>
);

const Presente = ({ document }: { document: DocumentVerification }) => (
  <section aria-labelledby="titre-attestation" className="carte">
    <h2 id="titre-attestation">{t.titre}</h2>
    <ul className="pile">
      <LigneDocument document={document} />
    </ul>
    <p className="discret">{t.lecture}</p>
    <Envoi libelle={t.remplacer} className="lien-bouton" />
  </section>
);

/** Le fichier est contrôlé ici avant de partir ; le serveur relit ensuite son contenu. */
async function controlerPuisEnvoyer(fichier: File) {
  const controle = documentVerification.safeParse([fichier]);
  if (!controle.success) {
    throw new ErreurApi(400, controle.error.issues[0]?.message ?? textes.erreurs.inattendue);
  }
  return envoyerAttestation(controle.data);
}

function Envoi({ libelle, className }: { libelle: string; className: string }) {
  const annoncer = useAnnoncer();
  const { mutate, isPending, error } = useMutation({
    mutationFn: controlerPuisEnvoyer,
    onSuccess: () => annoncer(t.envoyee),
  });
  return (
    <>
      <ChoixFichier
        libelle={isPending ? t.enCours : libelle}
        accept={FORMATS_ACCEPTES}
        enCours={isPending}
        choisir={mutate}
        className={className}
      />
      {error && <p role="alert">{messageDe(error)}</p>}
    </>
  );
}
