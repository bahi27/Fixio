import type { ReactNode } from 'react';
import { Page } from '../composants/Page';
import { LienContact } from '../composants/LienContact';
import { textes } from '../textes';
import { CGU, CONFIDENTIALITE, CONTACT, MENTIONS_LEGALES } from '../textes/legaux';
import type { Section } from '../textes/legaux';

const { legal } = textes;

/** Texte modèle : l'avertissement est en tête de chaque page, impossible à manquer. */
interface Proprietes {
  titre: string;
  sections: readonly Section[];
  children?: ReactNode;
}

function PageLegale({ titre, sections, children }: Proprietes) {
  return (
    <Page titre={titre} classe="page-etroite page-legale">
      <p className="information avertissement-modele">
        <strong>{legal.modele}</strong>
      </p>
      {sections.map(([intitule, paragraphes]) => (
        <section key={intitule}>
          <h2>{intitule}</h2>
          {paragraphes.map((paragraphe) => (
            <p key={paragraphe}>{paragraphe}</p>
          ))}
        </section>
      ))}
      {children}
    </Page>
  );
}

export const Cgu = () => <PageLegale titre={legal.cgu} sections={CGU} />;

export const Confidentialite = () => (
  <PageLegale titre={legal.confidentialite} sections={CONFIDENTIALITE} />
);

export const MentionsLegales = () => (
  <PageLegale titre={legal.mentions} sections={MENTIONS_LEGALES} />
);

export const Contact = () => (
  <PageLegale titre={legal.contact} sections={CONTACT}>
    <p>
      <LienContact />
    </p>
  </PageLegale>
);
