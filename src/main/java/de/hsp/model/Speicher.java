/*
 * HSP – Hamburger Spieltags-Programm
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hsp.model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Speichert Spieltage und Einstellungen als JSON im Datenordner (Standard: Ordner „HSP“ im Benutzerordner). */
public final class Speicher {
    public static final int FORMAT = 1;
    private final Path ordner;

    public Speicher(Path ordner) {
        this.ordner = ordner;
    }

    public static Speicher standard() {
        String o = System.getProperty("hsp.daten");
        return new Speicher(o != null ? Path.of(o) : Path.of(System.getProperty("user.home"), "HSP"));
    }

    public Path ordner() {
        return ordner;
    }

    // ---------- Spieltage ----------

    public List<Spieltag> ladeSpieltage() throws IOException {
        Path p = ordner.resolve("spieltage.json");
        List<Spieltag> l = new ArrayList<>();
        if (!Files.exists(p)) return l;
        Object o = Json.lies(Files.readString(p, StandardCharsets.UTF_8));
        if (o instanceof Map<?, ?> m && m.get("spieltage") instanceof List<?> li) {
            for (Object x : li) if (x instanceof Map<?, ?> mm) l.add(spieltag(mm));
        }
        return l;
    }

    public void speichereSpieltage(List<Spieltag> l) throws IOException {
        List<Object> li = new ArrayList<>();
        for (Spieltag t : l) li.add(karte(t));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("format", FORMAT);
        m.put("spieltage", li);
        schreibe("spieltage.json", Json.schreibe(m));
    }

    private void schreibe(String name, String text) throws IOException {
        Files.createDirectories(ordner);
        Path ziel = ordner.resolve(name);
        Path tmp = ordner.resolve(name + ".neu");
        Files.writeString(tmp, text, StandardCharsets.UTF_8);
        if (Files.exists(ziel)) Files.copy(ziel, ordner.resolve(name + ".bak"), StandardCopyOption.REPLACE_EXISTING);
        Files.move(tmp, ziel, StandardCopyOption.REPLACE_EXISTING);
    }

    public static Map<String, Object> karte(Spieltag t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.id);
        m.put("liga", t.liga);
        m.put("spieltag", t.spieltagNr);
        m.put("datum", t.datum == null ? "" : t.datum.toString());
        m.put("uhrzeit", t.uhrzeit);
        m.put("spielort", t.spielort);
        m.put("spielnummer", t.spielnummer);
        m.put("system", t.system().name());
        m.put("gestartet", t.gestartet);
        m.put("doppelAufgedeckt", t.doppelAufgedeckt);
        m.put("bemerkung", t.bemerkung);
        m.put("live", t.live);
        m.put("heim", mannschaft(t.heim));
        m.put("gast", mannschaft(t.gast));
        List<Object> sp = new ArrayList<>();
        for (Spiel s : t.spiele) {
            Map<String, Object> x = new LinkedHashMap<>();
            List<Object> saetze = new ArrayList<>();
            for (int[] a : s.saetze) saetze.add(a[0] + ":" + a[1]);
            x.put("saetze", saetze);
            if (s.laufend != null) x.put("laufend", s.laufend[0] + ":" + s.laufend[1]);
            if (s.punkte.length() > 0) x.put("punkte", s.punkte.toString());
            if (s.ersterAufschlag != 0) x.put("ersterAufschlag", String.valueOf(s.ersterAufschlag));
            if (s.auszeitA != 0) x.put("auszeitA", s.auszeitA);
            if (s.auszeitB != 0) x.put("auszeitB", s.auszeitB);
            if (s.auszeitSeitA != 0) x.put("auszeitSeitA", s.auszeitSeitA);
            if (s.auszeitSeitB != 0) x.put("auszeitSeitB", s.auszeitSeitB);
            if (s.begonnen) x.put("begonnen", true);
            if (!s.tisch.isEmpty()) x.put("tisch", s.tisch);
            if (s.kampflos != 0) x.put("kampflos", String.valueOf(s.kampflos));
            sp.add(x);
        }
        m.put("spiele", sp);
        return m;
    }

    private static Map<String, Object> mannschaft(Mannschaft ma) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", ma.name);
        List<Object> l = new ArrayList<>();
        for (Spieler s : ma.meldung) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("id", s.id);
            x.put("name", s.name);
            x.put("rang", s.rang);
            x.put("ersatz", s.ersatz);
            x.put("anwesend", s.anwesend);
            x.put("aufgestellt", s.aufgestellt);
            l.add(x);
        }
        m.put("meldung", l);
        List<Object> d = new ArrayList<>();
        for (int[] p : ma.doppel) d.add(List.of(p[0], p[1]));
        m.put("doppel", d);
        m.put("freieFolge", new ArrayList<>(ma.freieFolge));
        m.put("doppelAbgegeben", ma.doppelAbgegeben);
        m.put("wenigerDoppel", ma.wenigerDoppel);
        return m;
    }

    public static Spieltag spieltag(Map<?, ?> m) {
        Spieltag t = new Spieltag();
        t.id = str(m, "id", t.id);
        t.liga = str(m, "liga", "");
        t.spieltagNr = str(m, "spieltag", "");
        String d = str(m, "datum", "");
        try {
            t.datum = d.isEmpty() ? null : LocalDate.parse(d);
        } catch (RuntimeException e) {
            t.datum = null;
        }
        t.uhrzeit = str(m, "uhrzeit", "");
        t.spielort = str(m, "spielort", "");
        t.spielnummer = str(m, "spielnummer", "");
        try {
            t.setzeSystemRoh(Spielsystem.valueOf(str(m, "system", "SECHSER_PAARKREUZ")));
        } catch (IllegalArgumentException e) {
            t.setzeSystemRoh(Spielsystem.SECHSER_PAARKREUZ);
        }
        t.gestartet = bool(m, "gestartet");
        t.doppelAufgedeckt = bool(m, "doppelAufgedeckt");
        t.bemerkung = str(m, "bemerkung", "");
        t.live = bool(m, "live");
        if (m.get("heim") instanceof Map<?, ?> h) leseMannschaft(t.heim, h);
        if (m.get("gast") instanceof Map<?, ?> g) leseMannschaft(t.gast, g);
        if (m.get("spiele") instanceof List<?> sp) {
            for (int k = 0; k < sp.size() && k < t.spiele.size(); k++) {
                if (!(sp.get(k) instanceof Map<?, ?> x)) continue;
                Spiel s = t.spiele.get(k);
                if (x.get("saetze") instanceof List<?> sa) {
                    for (Object o : sa) {
                        int[] a = paar(String.valueOf(o));
                        if (a != null) s.saetze.add(a);
                    }
                }
                s.laufend = x.containsKey("laufend") ? paar(str(x, "laufend", "")) : null;
                s.punkte.append(str(x, "punkte", ""));
                String ea = str(x, "ersterAufschlag", "");
                s.ersterAufschlag = ea.isEmpty() ? 0 : ea.charAt(0);
                s.auszeitA = (int) num(x, "auszeitA");
                s.auszeitB = (int) num(x, "auszeitB");
                s.auszeitSeitA = num(x, "auszeitSeitA");
                s.auszeitSeitB = num(x, "auszeitSeitB");
                s.begonnen = bool(x, "begonnen");
                s.tisch = str(x, "tisch", "");
                String kl = str(x, "kampflos", "");
                s.kampflos = kl.isEmpty() ? 0 : kl.charAt(0);
            }
        }
        return t;
    }

    private static void leseMannschaft(Mannschaft ma, Map<?, ?> m) {
        ma.name = str(m, "name", "");
        if (m.get("meldung") instanceof List<?> l) {
            for (Object o : l) {
                if (!(o instanceof Map<?, ?> x)) continue;
                int id = (int) num(x, "id");
                Spieler s = new Spieler(id, str(x, "name", ""), str(x, "rang", ""), bool(x, "ersatz"));
                s.anwesend = !Boolean.FALSE.equals(x.get("anwesend"));
                s.aufgestellt = !Boolean.FALSE.equals(x.get("aufgestellt"));
                ma.meldung.add(s);
                ma.merkeId(id);
            }
        }
        if (m.get("doppel") instanceof List<?> d) {
            for (Object o : d) {
                if (o instanceof List<?> p && p.size() == 2) {
                    ma.doppel.add(new int[] {(int) zahl(p.get(0)), (int) zahl(p.get(1))});
                }
            }
        }
        if (m.get("freieFolge") instanceof List<?> f) for (Object o : f) ma.freieFolge.add((int) zahl(o));
        ma.doppelAbgegeben = bool(m, "doppelAbgegeben");
        ma.wenigerDoppel = bool(m, "wenigerDoppel");
    }

    private static int[] paar(String t) {
        String[] p = t.split(":");
        if (p.length != 2) return null;
        try {
            return new int[] {Integer.parseInt(p[0].trim()), Integer.parseInt(p[1].trim())};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static String str(Map<?, ?> m, String k, String std) {
        Object o = m.get(k);
        return o == null ? std : String.valueOf(o);
    }

    static boolean bool(Map<?, ?> m, String k) {
        return Boolean.TRUE.equals(m.get(k));
    }

    static long num(Map<?, ?> m, String k) {
        return zahl(m.get(k));
    }

    static long zahl(Object o) {
        if (o instanceof Number n) return n.longValue();
        try {
            return o == null ? 0 : Long.parseLong(String.valueOf(o));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ---------- Einstellungen ----------

    public Map<String, String> ladeEinstellungen() {
        Map<String, String> e = new LinkedHashMap<>();
        Path p = ordner.resolve("einstellungen.json");
        try {
            if (Files.exists(p) && Json.lies(Files.readString(p, StandardCharsets.UTF_8)) instanceof Map<?, ?> m) {
                for (Map.Entry<?, ?> x : m.entrySet()) e.put(String.valueOf(x.getKey()), x.getValue() == null ? "" : String.valueOf(x.getValue()));
            }
        } catch (IOException | RuntimeException ex) {
            // beschädigte Einstellungen: mit Standardwerten weiter
        }
        return e;
    }

    public void speichereEinstellungen(Map<String, String> e) throws IOException {
        schreibe("einstellungen.json", Json.schreibe(new LinkedHashMap<String, Object>(e)));
    }
}
