/*
 * HSP – Hamburger Spieltags-Programm
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hsp.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Mannschafts-Spielsysteme mit Spielfolge (DTTB-WO Abschnitt E 6 bzw. Spielformulare) und Spielende.
 * Ein Eintrag der Spielfolge lautet "A1-B2" (Einzel) oder "DA1-DB2" (Doppel).
 */
public enum Spielsystem {
    SECHSER_PAARKREUZ("Sechser-Paarkreuz", "Sechser-Mannschaften", 6, 6, 4, 9, true, false,
            "DA1-DB2,DA2-DB1,DA3-DB3,A1-B2,A2-B1,A3-B4,A4-B3,A5-B6,A6-B5,A1-B1,A2-B2,A3-B3,A4-B4,A5-B5,A6-B6,DA1-DB1"),
    VIERER_PAARKREUZ("Vierer-Paarkreuz (HTTV)", "Vierer-Mannschaften", 4, 4, 3, 7, false, false,
            "DA1-DB2,DA2-DB1,A1-B2,A2-B1,A3-B4,A4-B3,A1-B1,A2-B2,A3-B3,A4-B4,DA2-DB2,DA1-DB1"),
    BUNDESSYSTEM("Bundessystem", "Vierer-Mannschaften", 4, 4, 3, 6, false, false,
            "DA1-DB1,DA2-DB2,A1-B2,A2-B1,A3-B4,A4-B3,A1-B1,A2-B2,A3-B3,A4-B4"),
    WERNER_SCHEFFLER("Werner-Scheffler-System", "Vierer-Mannschaften", 4, 4, 3, 8, false, false,
            "DA1-DB1,DA2-DB2,A1-B2,A2-B1,A3-B4,A4-B3,A1-B1,A2-B2,A3-B3,A4-B4,A3-B1,A1-B3,A2-B4,A4-B2"),
    BRAUNSCHWEIGER_33("Braunschweiger System 3er gegen 3er (Mod. Schwedisches Liga-System)", "Dreier-Mannschaften", 3, 3, 2, 0, false, false,
            "DA1-DB1,A1-B2,A2-B1,A3-B2,A2-B3,A1-B1,A3-B3,A2-B2,A3-B1,A1-B3"),
    BRAUNSCHWEIGER_43("Braunschweiger System 4er gegen 3er", "Dreier-/Vierer-Mannschaften", 4, 3, 2, 0, false, false,
            "DA1-DB1,A3-B3,A1-B2,A2-B1,A4-B2,A1-B1,A4-B3,A2-B2,A1-B3,A3-B1"),
    BRAUNSCHWEIGER_34("Braunschweiger System 3er gegen 4er", "Dreier-/Vierer-Mannschaften", 3, 4, 2, 0, false, false,
            "DA1-DB1,A3-B3,A2-B1,A1-B2,A2-B4,A1-B1,A3-B4,A2-B2,A3-B1,A1-B3"),
    BRAUNSCHWEIGER_44("Braunschweiger System 4er gegen 4er (Mod. Bundessystem)", "Vierer-Mannschaften", 4, 4, 3, 0, false, false,
            "DA1-DB1,DA2-DB2,A1-B1,A2-B2,A3-B3,A4-B4,A1-B2,A2-B1,A3-B4,A4-B3"),
    SWAYTHLING("Mod. Swaythling-Cup-System", "Dreier-Mannschaften", 3, 3, 2, 4, false, true,
            "A1-B2,A2-B1,A3-B3,DA1-DB1,A1-B1,A3-B2,A2-B3"),
    CORBILLON("Corbillon-Cup-System", "Zweier-Mannschaften", 2, 2, 2, 3, false, true,
            "A1-B1,A2-B2,DA1-DB1,A1-B2,A2-B1");

    /** Ein Eintrag der Spielfolge. pos = 1-basierte Einzel- bzw. Doppelposition. */
    public record Paarung(boolean doppel, int posA, int posB) {
        public String code() {
            return doppel ? "D" + posA + " – D" + posB : "A" + posA + " – B" + posB;
        }
    }

    private final String name;
    private final String gruppe;
    private final int spielerA;
    private final int spielerB;
    private final int mindeststaerke;
    private final int siegpunkte;
    private final boolean platzziffer;
    private final boolean freieReihenfolge;
    private final List<Paarung> folge = new ArrayList<>();

    Spielsystem(String name, String gruppe, int a, int b, int min, int sieg, boolean pz, boolean frei, String seq) {
        this.name = name;
        this.gruppe = gruppe;
        this.spielerA = a;
        this.spielerB = b;
        this.mindeststaerke = min;
        this.siegpunkte = sieg;
        this.platzziffer = pz;
        this.freieReihenfolge = frei;
        for (String s : seq.split(",")) {
            String[] p = s.split("-");
            boolean d = p[0].startsWith("D");
            folge.add(new Paarung(d, Integer.parseInt(p[0].replaceAll("\\D", "")), Integer.parseInt(p[1].replaceAll("\\D", ""))));
        }
    }

    public String anzeige() { return name; }
    public String gruppe() { return gruppe; }
    public int spieler(boolean heim) { return heim ? spielerA : spielerB; }
    public int mindeststaerke() { return mindeststaerke; }
    /** Punkte für den Sieg; 0 = alle Spiele werden ausgetragen. */
    public int siegpunkte() { return siegpunkte; }
    public boolean platzziffer() { return platzziffer; }
    /** Corbillon- und Swaythling-Cup: Einzelreihenfolge frei. */
    public boolean freieReihenfolge() { return freieReihenfolge; }
    public List<Paarung> folge() { return List.copyOf(folge); }
    public int anzahlSpiele() { return folge.size(); }

    public int anzahlDoppel() {
        return (int) folge.stream().filter(Paarung::doppel).mapToInt(Paarung::posA).max().orElse(0);
    }

    public int anzahlEinzel() {
        return (int) folge.stream().filter(p -> !p.doppel()).count();
    }

    /** Unentschieden ist möglich, wenn alle Spiele ausgetragen werden können und ihre Zahl gerade ist. */
    public boolean unentschiedenMoeglich() {
        int n = anzahlSpiele();
        return n % 2 == 0 && (siegpunkte == 0 || siegpunkte == n / 2 + 1);
    }

    public String beschreibung() {
        String s = spielerA == spielerB ? spielerA + " Spieler" : spielerA + " gegen " + spielerB + " Spieler";
        return s + " · " + (anzahlDoppel() == 1 ? "1 Doppel" : anzahlDoppel() + " Doppel") + " + " + anzahlEinzel() + " Einzel ("
                + anzahlSpiele() + " Spiele) · " + (siegpunkte == 0 ? "alle Spiele werden ausgetragen" : "Spielende beim " + siegpunkte + ". Punkt");
    }

    @Override
    public String toString() { return name; }
}
