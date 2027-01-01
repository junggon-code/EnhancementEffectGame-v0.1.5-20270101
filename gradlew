#!/usr/bin/env sh
set -eu
VERSION=8.9
BOOTSTRAP="${HOME}/.gradle/bootstrap"
GRADLE_HOME="${BOOTSTRAP}/gradle-${VERSION}"
if [ ! -x "${GRADLE_HOME}/bin/gradle" ]; then
  mkdir -p "${BOOTSTRAP}"
  ARCHIVE="${BOOTSTRAP}/gradle-${VERSION}-bin.zip"
  curl -fL "https://services.gradle.org/distributions/gradle-${VERSION}-bin.zip" -o "${ARCHIVE}"
  unzip -oq "${ARCHIVE}" -d "${BOOTSTRAP}"
  rm -f "${ARCHIVE}"
fi
exec "${GRADLE_HOME}/bin/gradle" "$@"
