import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { lireDemandesDisponibles } from '../api/artisan';
import { ErreurApi } from '../api/erreurs';
import type { DemandeArtisan } from '../api/schemas';
import { Liste } from '../composants/Liste';
import { nomMetier, useMetiers } from '../composants/metiers';
import { Page } from '../composants/Page';
import { usePage } from '../composants/parametres';
import { formaterDate } from '../format';
import { textes } from '../textes';

const { artisan: t } = textes;

export function DemandesDisponibles() {
  const page = usePage();
  const requete = useQuery({
    queryKey: ['demandes-disponibles', page],
    queryFn: () => lireDemandesDisponibles(page),
    placeholderData: keepPreviousData,
  });
  const refuse = requete.error instanceof ErreurApi && requete.error.statut === 403;
  return (
    <Page titre={t.demandesTitre}>
      {refuse ? (
        <ProfilAVerifier />
      ) : (
        <Liste requete={requete} vide={t.demandesVide}>
          {(demande) => <Resume demande={demande} />}
        </Liste>
      )}
    </Page>
  );
}

function ProfilAVerifier() {
  return (
    <div className="information">
      <p>{t.nonVerifie}</p>
      <Link to="/artisan/profil">{t.voirProfil}</Link>
    </div>
  );
}

function Resume({ demande }: { demande: DemandeArtisan }) {
  const metiers = useMetiers();
  const lieu = `${demande.codePostal} ${demande.ville}`;
  return (
    <>
      <h2>
        <Link to={`/artisan/demandes/${demande.id}`}>{demande.titre}</Link>
      </h2>
      <p>{`${nomMetier(metiers.data, demande.specialiteId)}, ${lieu}`}</p>
      <p className="discret">
        {textes.demandes.pour(formaterDate(demande.dateInterventionSouhaitee))}
      </p>
    </>
  );
}
