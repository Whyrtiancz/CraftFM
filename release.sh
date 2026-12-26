#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROPS="$SCRIPT_DIR/gradle.properties"

# Lecture de minecraft_version (ex. "26.4.1")
MC_VERSION=$(grep -E '^minecraft_version=' "$PROPS" | cut -d= -f2 | tr -d '[:space:]')
# Forme courte pour le nom de fichier : "26.4.1" → "26-4"
MC_SHORT=$(echo "$MC_VERSION" | awk -F. '{print $1"-"$2}')

# Date du jour
YEAR=$(date +%y)   # ex. 26
MONTH=$(date +%m)  # ex. 12 (zéro-padded)
PREFIX="${YEAR}.${MONTH}."

# Lecture du mod_version actuel
CURRENT=$(grep -E '^mod_version=' "$PROPS" | cut -d= -f2 | tr -d '[:space:]')

# Calcul du compteur
if [[ "$CURRENT" == ${PREFIX}* ]]; then
    N="${CURRENT#${PREFIX}}"
    [[ "$N" =~ ^[0-9]+$ ]] && N=$((N + 1)) || N=0
else
    N=0
fi

NEW_VERSION="${YEAR}.${MONTH}.${N}"
echo "→ CraftFM $NEW_VERSION | MC $MC_VERSION"

# Mise à jour de mod_version dans gradle.properties
sed -i "s/^mod_version=.*/mod_version=${NEW_VERSION}/" "$PROPS"

# Build
"$SCRIPT_DIR/gradlew" shadowJar

# Renommage du JAR
SRC="$SCRIPT_DIR/build/libs/craftfm-${NEW_VERSION}.jar"
if [[ ! -f "$SRC" ]]; then
    echo "ERREUR : JAR introuvable : $SRC" >&2
    exit 1
fi

VER_DASHED="${NEW_VERSION//./-}"
DST="$SCRIPT_DIR/build/libs/CraftFM_${MC_SHORT}_${VER_DASHED}.jar"
cp "$SRC" "$DST"
echo "✓ $DST"
