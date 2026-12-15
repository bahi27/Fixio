#!/bin/sh
# Sauvegarde de Coup de Pro : base PostgreSQL (format custom de pg_dump) et dossier des fichiers.
#
# Usage : deploiement/sauvegarde.sh <dossier-de-destination>
# Variables :
#   PGHOST, PGPORT, PGUSER, PGPASSWORD, PGDATABASE : connexion a la base (variables libpq)
#   BAHI27_FICHIERS : dossier des fichiers envoyes (photos et documents), lu seulement
#   BAHI27_SAUVEGARDE_JOURS : nombre de jours de sauvegardes gardees sur place (14 par defaut)
#
# Produit bahi27-<date>.dump, fichiers-<date>.tar.gz et bahi27-<date>.sha256. La copie hors du
# serveur, chiffree, est a faire ensuite (voir docs/mise-en-production.md).
set -eu

destination=${1:?usage : sauvegarde.sh <dossier-de-destination>}
fichiers=${BAHI27_FICHIERS:?BAHI27_FICHIERS : dossier des fichiers envoyes}
jours=${BAHI27_SAUVEGARDE_JOURS:-14}
horodatage=$(date -u +%Y%m%dT%H%M%SZ)

mkdir -p "$destination"
umask 077
cd "$destination"

pg_dump --format=custom --no-owner --no-privileges --file "bahi27-$horodatage.dump.part"
mv "bahi27-$horodatage.dump.part" "bahi27-$horodatage.dump"
tar -C "$fichiers" -czf "fichiers-$horodatage.tar.gz.part" .
mv "fichiers-$horodatage.tar.gz.part" "fichiers-$horodatage.tar.gz"
sha256sum "bahi27-$horodatage.dump" "fichiers-$horodatage.tar.gz" > "bahi27-$horodatage.sha256"

# Rotation locale : seules les sauvegardes completes plus anciennes sont effacees.
find . -maxdepth 1 \( -name 'bahi27-*' -o -name 'fichiers-*' \) -mtime "+$jours" -type f -delete

echo "Sauvegarde terminee : $destination/bahi27-$horodatage.dump et fichiers-$horodatage.tar.gz"
