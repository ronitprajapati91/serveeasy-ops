#!/usr/bin/env bash
# Builds the Flutter Service Catalogue as local Maven AARs consumed by :app.
# Re-run after changing anything in flutter_catalogue/.
#
# Gradle is pinned to a JDK 17 for this step: the Dokka version used by the
# Flutter module's AGP cannot parse JDK 25 version strings (Android Studio's JBR).
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"

if [[ -z "${FLUTTER_AAR_JDK:-}" ]]; then
  FLUTTER_AAR_JDK="$(/usr/libexec/java_home -v 17 2>/dev/null || true)"
fi
if [[ -n "${FLUTTER_AAR_JDK}" ]]; then
  export GRADLE_OPTS="${GRADLE_OPTS:-} -Dorg.gradle.java.home=${FLUTTER_AAR_JDK}"
  echo "Using JDK for Flutter AAR build: ${FLUTTER_AAR_JDK}"
else
  echo "warning: no JDK 17 found; set FLUTTER_AAR_JDK=/path/to/jdk17 if the build fails in Dokka" >&2
fi

cd "$ROOT/flutter_catalogue"
flutter pub get
flutter build aar --no-profile
