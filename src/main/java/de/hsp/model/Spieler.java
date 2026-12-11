/*
 * HSP – Hamburger Spieltags-Programm
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hsp.model;

/** Ein Spieler der Mannschaftsmeldung. */
public final class Spieler {
    public final int id;
    public String name;
    /** Rang laut Mannschaftsmeldung, z. B. "1.3" oder "3.2" für Ersatzspieler. */
    public String rang;
    public boolean ersatz;
    /** Bei der Begrüßung anwesend. */
    public boolean anwesend = true;
    /** In der Einzelaufstellung dieses Spieltags. */
    public boolean aufgestellt = true;

    public Spieler(int id, String name, String rang, boolean ersatz) {
        this.id = id;
        this.name = name;
        this.rang = rang;
        this.ersatz = ersatz;
    }

    /** Vergleicht Ränge wie "1.2" &lt; "1.10" &lt; "2.1"; unbekannte Ränge stehen hinten. */
    static int vergleicheRang(String a, String b) {
        String[] x = a == null ? new String[0] : a.trim().split("\\.");
        String[] y = b == null ? new String[0] : b.trim().split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? zahl(x[i]) : -1;
            int q = i < y.length ? zahl(y[i]) : -1;
            if (p != q) return Integer.compare(p, q);
        }
        return 0;
    }

    private static int zahl(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return 9999;
        }
    }

    /** Nachname bzw. Name ohne Vornamen ("Hansen, Ole" → "Hansen"). */
    public String kurz() {
        int k = name.indexOf(',');
        return k > 0 ? name.substring(0, k).trim() : name.trim();
    }
}
