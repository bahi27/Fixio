#!/bin/sh
# Sauvegarde de Fixio : base PostgreSQL (format custom de pg_dump) et dossier des fichiers.
#
# Usage : deploiement/sauvegarde.sh <dossier-de-destination>
# Variables :
#   PGHOST, PGPORT, PGUSER, PGPASSWORD, PGDATABASE : connexion a la base (variables libpq)
#   FIXIO_FICHIERS : dossier des fichiers envoyes (photos et documents), lu seulement
#   FIXIO_SAUVEGARDE_JOURS : nombre de jours de sauvegardes gardees sur place (14 par defaut)
#
# Produit fixio-<date>.dump, fichiers-<date>.tar.gz et fixio-<date>.sha256. La copie hors du
# serveur, chiffree, est a faire ensuite (voir docs/mise-en-production.md).
set -eu

destination=${1:?usage : sauvegarde.sh <dossier-de-destination>}
fichiers=${FIXIO_FICHIERS:?FIXIO_FICHIERS : dossier des fichiers envoyes}
jours=${FIXIO_SAUVEGARDE_JOURS:-14}
horodatage=$(date -u +%Y%m%dT%H%M%SZ)

mkdir -p "$destination"
umask 077
cd "$destination"

pg_dump --format=custom --no-owner --no-privileges --file "fixio-$horodatage.dump.part"
mv "fixio-$horodatage.dump.part" "fixio-$horodatage.dump"
tar -C "$fichiers" -czf "fichiers-$horodatage.tar.gz.part" .
mv "fichiers-$horodatage.tar.gz.part" "fichiers-$horodatage.tar.gz"
sha256sum "fixio-$horodatage.dump" "fichiers-$horodatage.tar.gz" > "fixio-$horodatage.sha256"

# Rotation locale : seules les sauvegardes completes plus anciennes sont effacees.
find . -maxdepth 1 \( -name 'fixio-*' -o -name 'fichiers-*' \) -mtime "+$jours" -type f -delete

echo "Sauvegarde terminee : $destination/fixio-$horodatage.dump et fichiers-$horodatage.tar.gz"
