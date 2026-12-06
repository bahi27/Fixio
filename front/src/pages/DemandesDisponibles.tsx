import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { lireDemandesDisponibles } from '../api/artisan';
import { ErreurApi } from '../api/erreurs';
import { CarteDemandeArtisan } from '../composants/CartesDemandes';
import { Icone } from '../composants/Icone';
import { Liste } from '../composants/Liste';
import { Page } from '../composants/Page';
import { usePage } from '../composants/parametres';
import { textes } from '../textes';

const { artisan: t } = textes;

export function DemandesDisponibles() {
  const page = usePage();
  const requete = useDemandesDisponibles(page);
  return (
    <Page titre={t.demandesTitre}>
      {estRefus(requete.error) ? (
        <ProfilAVerifier />
      ) : (
        <Liste requete={requete} vide={t.demandesVide} grille>
          {(demande) => <CarteDemandeArtisan demande={demande} />}
        </Liste>
      )}
    </Page>
  );
}

export function useDemandesDisponibles(page: number) {
  return useQuery({
    queryKey: ['demandes-disponibles', page],
    queryFn: () => lireDemandesDisponibles(page),
    placeholderData: keepPreviousData,
  });
}

/** Un artisan dont le profil n'est pas vérifié reçoit un refus : on lui dit quoi faire. */
export const estRefus = (erreur: Error | null) =>
  erreur instanceof ErreurApi && erreur.statut === 403;

export function ProfilAVerifier() {
  return (
    <div className="information avec-icone-bloc">
      <Icone nom="verifie" />
      <div>
        <p>{t.nonVerifie}</p>
        <Link to="/artisan/profil">{t.voirProfil}</Link>
      </div>
    </div>
  );
}
