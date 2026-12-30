# 016. Inviter un artisan par un lien envoyé par SMS

**Contexte.** L'administrateur démarche des artisans par téléphone. Il veut préparer leur fiche et
leur laisser seulement leur compte à créer.

**Choix.** Une table `invitation_artisan` (V35) garde la fiche et l'empreinte du jeton. Le compte et
le profil naissent ensemble quand l'artisan valide, avec les services d'inscription existants. Le
SMS part du téléphone de l'administrateur (lien `sms:`), ou le lien est copié. Deux routes publiques,
acceptées par le propriétaire : lire la fiche et la valider, avec le jeton dans le corps.

**Écarté.** Envoi par un service de SMS (payant, un prestataire et un port de plus) ; créer le compte
avant l'accord de l'artisan ; le métier Autre, que l'artisan doit préciser lui-même.

**Conséquences.** Le lien vaut 7 jours, ne sert qu'une fois et n'est montré qu'une fois ; une
nouvelle invitation pour le même SIRET le remplace. Qui possède le lien peut s'inscrire à la place de
l'artisan : la vérification des documents reste obligatoire.
