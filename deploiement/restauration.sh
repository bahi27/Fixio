#!/bin/sh
# Restauration de Coup de Pro a partir d'une sauvegarde de deploiement/sauvegarde.sh.
# DESTRUCTIF : la base cible est videe puis rechargee, les fichiers sont remplaces.
#
# Usage : BAHI27_RESTAURATION_CONFIRMEE=oui deploiement/restauration.sh <bahi27-date.dump>
# Variables :
#   PGHOST, PGPORT, PGUSER, PGPASSWORD, PGDATABASE : base CIBLE (variables libpq)
#   BAHI27_FICHIERS : dossier des fichiers a remplacer
#
# L'application doit etre arretee pendant la restauration.
set -eu

dump=${1:?usage : restauration.sh <bahi27-date.dump>}
fichiers=${BAHI27_FICHIERS:?BAHI27_FICHIERS : dossier des fichiers envoyes}
if [ "${BAHI27_RESTAURATION_CONFIRMEE:-}" != "oui" ]; then
  echo "Restauration destructive de la base $PGDATABASE et de $fichiers." >&2
  echo "Relancer avec BAHI27_RESTAURATION_CONFIRMEE=oui." >&2
  exit 2
fi

dossier=$(dirname "$dump")
horodatage=$(basename "$dump" .dump | sed 's/^bahi27-//')
archive="$dossier/fichiers-$horodatage.tar.gz"

# Les empreintes refusent une sauvegarde abimee avant de toucher a quoi que ce soit.
(cd "$dossier" && sha256sum -c "bahi27-$horodatage.sha256")

pg_restore --clean --if-exists --no-owner --no-privileges --single-transaction \
  --exit-on-error --dbname "$PGDATABASE" "$dump"

find "$fichiers" -mindepth 1 -delete
tar -C "$fichiers" -xzf "$archive"

echo "Restauration terminee depuis $dump"
