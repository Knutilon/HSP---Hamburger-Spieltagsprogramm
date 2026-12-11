/*
 * HSP – Hamburger Spieltags-Programm
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hsp;

/** Startpunkt der ausführbaren JAR-Datei (nötig, damit JavaFX aus einer „fat jar“ ohne Modulpfad startet). */
public final class Launcher {
    private Launcher() {
    }

    public static void main(String[] args) {
        HspApp.main(args);
    }
}
