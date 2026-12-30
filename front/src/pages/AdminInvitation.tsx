import { useState } from 'react';
import { z } from 'zod';
import { inviterArtisan } from '../api/admin';
import type { FicheInvitation } from '../api/admin';
import type { InvitationEnvoyable } from '../api/schemas';
import { Bouton } from '../composants/Bouton';
import { Champ } from '../composants/Champ';
import { ChampMetier } from '../composants/ChampMetier';
import { Donnees } from '../composants/Donnees';
import { Formulaire } from '../composants/Formulaire';
import { ChampVille } from '../composants/FormulairesProfil';
import { estAutre, useMetiers } from '../composants/metiers';
import { PageDeSection } from '../composants/PageDeSection';
import { useFormulaire } from '../composants/useFormulaire';
import { choix, nomAffichage, siret, texte } from '../regles';
import { textes } from '../textes';

const { adminInvitation: t, profil, admin } = textes;

const schema = z.object({
  numeroSiret: siret,
  telephone: texte(20),
  specialiteId: choix,
  nomAffichage: nomAffichage(80),
  villeIntervention: texte(100),
});

type Prete = InvitationEnvoyable & FicheInvitation;

export function AdminInvitation() {
  const [prete, setPrete] = useState<Prete | null>(null);
  return (
    <PageDeSection>
      {prete ? (
        <LienPret invitation={prete} recommencer={() => setPrete(null)} />
      ) : (
        <Fiche quandPrete={setPrete} />
      )}
    </PageDeSection>
  );
}

function Fiche({ quandPrete }: { quandPrete: (invitation: Prete) => void }) {
  const etat = useFormulaire(schema, async (fiche) =>
    quandPrete({ ...fiche, ...(await inviterArtisan(fiche)) }),
  );
  return (
    <Formulaire etat={etat} envoi={t.creer}>
      <Champ nom="numeroSiret" etiquette={profil.siret} inputMode="numeric" />
      <Champ nom="telephone" type="tel" etiquette={t.telephone} aide={t.telephoneAide} />
      <Metier />
      <Champ nom="nomAffichage" etiquette={profil.nomAffichage} />
      <ChampVille />
    </Formulaire>
  );
}

/** Sans Autre : seul l'artisan peut préciser ce métier. */
function Metier() {
  return (
    <Donnees requete={useMetiers()}>
      {(metiers) => (
        <ChampMetier
          etiquette={profil.metier}
          precision={profil.precisionMetier}
          metiers={metiers}
          exclus={metiers.specialites.filter(estAutre).map(({ id }) => id)}
        />
      )}
    </Donnees>
  );
}

interface Pret {
  invitation: Prete;
  recommencer: () => void;
}

/** Le SMS part du téléphone de l'administrateur : le lien « sms: » ouvre ses messages, déjà remplis. */
function LienPret({ invitation, recommencer }: Pret) {
  const { lien, telephone, nomAffichage: nom, resultatAnnuaire } = invitation;
  const sms = `sms:${telephone.replace(/[^\d+]/g, '')}?&body=${encodeURIComponent(t.sms(lien))}`;
  return (
    <section className="formulaire">
      <h2>{t.pret(nom)}</h2>
      <p>{t.unique}</p>
      <p>
        {admin.annuaire} : {admin.annuaires[resultatAnnuaire]}
      </p>
      <a href={sms} className="bouton bouton-principal">
        {t.envoyerSms}
      </a>
      <Copier lien={lien} />
      <Bouton apparence="discret" onClick={recommencer}>
        {t.autre}
      </Bouton>
    </section>
  );
}

/** Le lien reste écrit en clair : on peut le copier à la main si le navigateur refuse. */
function Copier({ lien }: { lien: string }) {
  const [copie, setCopie] = useState(false);
  const copier = () => navigator.clipboard.writeText(lien).then(() => setCopie(true));
  return (
    <>
      <Champ nom="lien" etiquette={t.copier} value={lien} readOnly facultatif />
      <Bouton apparence="secondaire" onClick={() => void copier()}>
        {copie ? t.copie : t.copier}
      </Bouton>
    </>
  );
}
