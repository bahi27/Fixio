import { Link } from 'react-router-dom';
import { lireDemandesDisponibles } from '../api/artisan';
import { ErreurApi } from '../api/erreurs';
import { CarteDemandeArtisan } from '../composants/CartesDemandes';
import { Icone } from '../composants/Icone';
import { Liste } from '../composants/Liste';
import { PageDeSection } from '../composants/PageDeSection';
import { textes } from '../textes';
import { useListePaginee } from '../composants/listePaginee';
import { LienVers } from '../composants/SuiteListeVide';

const { artisan: t } = textes;

export function DemandesDisponibles() {
  const requete = useDemandesDisponibles();
  return (
    <PageDeSection>
      {estRefus(requete.error) ? (
        <ProfilAVerifier />
      ) : (
        <Liste
          requete={requete}
          vide={t.demandesVide}
          siVide={<LienVers chemin="/artisan/profil" texte={t.ajouterMetiers} />}
          grille
        >
          {(demande) => <CarteDemandeArtisan demande={demande} />}
        </Liste>
      )}
    </PageDeSection>
  );
}

export function useDemandesDisponibles() {
  return useListePaginee(['demandes-disponibles'], lireDemandesDisponibles);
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
