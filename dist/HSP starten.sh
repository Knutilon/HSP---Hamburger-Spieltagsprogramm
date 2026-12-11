#!/bin/sh
# HSP – Hamburger Spieltags-Programm
# Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
#
# SPDX-License-Identifier: AGPL-3.0-or-later
# Dieses Programm ist freie Software unter der GNU Affero General
# Public License v3.0; Einzelheiten in der Datei LICENSE.
# HSP starten – Linux
cd "$(dirname "$0")" || exit 1
mkdir -p "Protokoll" 2>/dev/null
JOPTS="-XX:ErrorFile=$(pwd)/Protokoll/hs_err_pid%p.log"
if [ -x "jre/bin/java" ]; then exec "jre/bin/java" "$JOPTS" -jar hsp.jar "$@"; fi
if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then exec "$JAVA_HOME/bin/java" "$JOPTS" -jar hsp.jar "$@"; fi
if command -v java >/dev/null 2>&1; then exec java "$JOPTS" -jar hsp.jar "$@"; fi
echo "HSP konnte nicht gestartet werden: Es wurde keine Java-Laufzeit gefunden."
echo "Der Ordner \"jre\" muss neben der Datei hsp.jar liegen (Archiv vollständig entpacken)."
read -r _
