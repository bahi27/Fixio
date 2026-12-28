/** Icônes dessinées au trait sur une grille de 24 : aucune bibliothèque, aucun fichier à charger. */

const cercle = (x: number, y: number, r: number) =>
  `M${x - r} ${y}a${r} ${r} 0 1 0 ${2 * r} 0a${r} ${r} 0 1 0 ${-2 * r} 0`;

const cadre = (x: number, y: number, l: number, h: number) =>
  `M${x + 2} ${y}h${l - 4}a2 2 0 0 1 2 2v${h - 4}a2 2 0 0 1-2 2h${4 - l}a2 2 0 0 1-2-2v${4 - h}a2 2 0 0 1 2-2z`;

const TRACES = {
  recherche: [cercle(11, 11, 7), 'M16.5 16.5L21 21'],
  plus: ['M12 5v14M5 12h14'],
  menu: ['M4 6h16M4 12h16M4 18h16'],
  fermer: ['M6 6l12 12M18 6L6 18'],
  utilisateur: [cercle(12, 8, 4), 'M4 21c0-4 3.6-6 8-6s8 2 8 6'],
  demandes: [cadre(5, 4, 14, 17), 'M9 3h6v3H9zM9 11h6M9 15h4'],
  missions: [cadre(3, 5, 18, 16), 'M3 10h18M8 3v4M16 3v4M9 15l2 2 4-4'],
  offres: ['M3 12V4h8l10 10-8 8z', cercle(7.5, 8, 1.5)],
  profil: [
    cadre(3, 5, 18, 14),
    cercle(9, 11, 2),
    'M6 16c.6-1.4 1.6-2 3-2s2.4.6 3 2M15 10h3M15 14h3',
  ],
  verifie: ['M12 3l8 3v6c0 5-3.4 8-8 9-4.6-1-8-4-8-9V6z', 'M8.5 12l2.5 2.5 4.5-5'],
  plomberie: ['M12 3c3.5 4.5 6 7.7 6 11a6 6 0 0 1-12 0c0-3.3 2.5-6.5 6-11z'],
  electricite: ['M13 2L4 14h7l-1 8 9-12h-7z'],
  serrurerie: [cercle(8, 16, 4), 'M11 13l9-9M16 8l3 3M14 10l2 2'],
  maconnerie: [cadre(3, 5, 18, 14), 'M3 9.7h18M3 14.3h18M9 5v4.7M15 9.7v4.6M9 14.3V19'],
  peinture: [cadre(4, 3, 14, 6), 'M18 6h2v5h-8v3', cadre(10.5, 14, 3, 7)],
  menuiserie: ['M14 3l7 7-3 3-7-7z', 'M12.5 8.5L3 18l3 3 9.5-9.5'],
  chauffage: [cadre(3, 6, 18, 13), 'M7.5 6v13M12 6v13M16.5 6v13M6 21v-2M18 21v-2'],
  electromenager: [cadre(5, 3, 14, 18), cercle(12, 13, 4), 'M8 6.5h.01M11 6.5h5'],
  vitrerie: [cadre(4, 4, 16, 16), 'M12 4v16M4 12h16'],
  carrelage: ['M12 3l9 9-9 9-9-9z', 'M7.5 7.5l9 9M16.5 7.5l-9 9'],
  toiture: ['M2 12l10-8 10 8', 'M5 10v10h14V10', 'M10 20v-5h4v5'],
  jardinage: ['M5 21c0-9 6-15 15-16-1 9-7 15-15 16z', 'M5 21l8-8'],
  nettoyage: ['M5 9h14l-1.5 12h-11z', 'M8 9a4 4 0 0 1 8 0', 'M9 13v4M15 13v4'],
  informatique: [cadre(4, 5, 16, 11), 'M2 19h20'],
  demenagement: ['M3 8l9-5 9 5v8l-9 5-9-5z', 'M3 8l9 5 9-5M12 13v8'],
  outil: ['M14.7 6.3a4 4 0 0 0-5.4 5.4L3 18l3 3 6.3-6.3a4 4 0 0 0 5.4-5.4l-2.6 2.6-2.4-.6-.6-2.4z'],
  lieu: ['M12 21s-7-6.2-7-11a7 7 0 0 1 14 0c0 4.8-7 11-7 11z', cercle(12, 10, 2.5)],
  calendrier: [cadre(3, 5, 18, 16), 'M3 10h18M8 3v4M16 3v4'],
  horloge: [cercle(12, 12, 9), 'M12 7v5l3 2'],
  sortie: ['M9 4H5v16h4M14 8l4 4-4 4M18 12H9'],
  cadenas: [cadre(5, 11, 14, 10), 'M8 11V7a4 4 0 0 1 8 0v4'],
  photo: [cadre(3, 5, 18, 14), cercle(8.5, 10, 1.5), 'M21 16l-5-5-8 8'],
  coche: ['M4.5 12.5l5 5L19.5 7'],
  information: [cercle(12, 12, 9), 'M12 11v5.5M12 7.5v.01'],
  alerte: ['M12 3.5L22 20.5H2z', 'M12 10v4.5M12 17.5v.01'],
  fleche: ['M5 12h14M13 6l6 6-6 6'],
  boite: ['M3 13h5l1.5 3h5l1.5-3h5', 'M5.5 5h13L21 13v6H3v-6z'],
  oeil: ['M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z', cercle(12, 12, 3)],
  cloche: ['M6 16V11a6 6 0 0 1 12 0v5l2 2H4z', 'M10 21h4'],
  etoile: ['M12 3l2.8 5.7 6.2.9-4.5 4.4 1 6.2L12 17.3l-5.5 2.9 1-6.2L3 9.6l6.2-.9z'],
  message: ['M4 5h16v11H9l-5 4z'],
  drapeau: ['M5 21V4M5 4h12l-2 4 2 4H5'],
  carte: [cadre(2, 5, 20, 14), 'M2 10h20M6 15h4'],
  oeilBarre: ['M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z', cercle(12, 12, 3), 'M4 4l16 16'],
  telephone: [
    'M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2',
  ],
  maison: ['M3 11l9-7 9 7', 'M5 9.5V20h14V9.5', 'M10 20v-6h4v6'],
  retour: ['M19 12H5M11 6l-6 6 6 6'],
  chevron: ['M9 6l6 6-6 6'],
  points: [cercle(5, 12, 1), cercle(12, 12, 1), cercle(19, 12, 1)],
} satisfies Record<string, string[]>;

export type NomIcone = keyof typeof TRACES;

interface Proprietes {
  nom: NomIcone;
  /** Texte lu à la place de l'icône. Sans titre, l'icône est décorative. */
  titre?: string;
}

export function Icone({ nom, titre }: Proprietes) {
  return (
    <svg
      className="icone"
      viewBox="0 0 24 24"
      role={titre ? 'img' : undefined}
      aria-label={titre}
      aria-hidden={titre ? undefined : true}
      focusable="false"
    >
      {TRACES[nom].map((trace) => (
        <path key={trace} d={trace} />
      ))}
    </svg>
  );
}
