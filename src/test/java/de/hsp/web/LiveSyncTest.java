/*
 * HSP – Hamburger Spieltags-Programm
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hsp.web;

import static org.junit.jupiter.api.Assertions.*;

import com.sun.net.httpserver.HttpServer;
import de.hsp.model.Spieltag;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;

class LiveSyncTest {

    @Test
    void sendenUndLoeschenMitNachholen() throws Exception {
        List<String> log = new CopyOnWriteArrayList<>();
        boolean[] an = {false};
        HttpServer srv = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        srv.createContext("/api/spieltage/", ex -> {
            String auth = ex.getRequestHeaders().getFirst("Authorization");
            int code = !an[0] ? 503 : "Bearer geheim".equals(auth) ? 204 : 403;
            log.add(ex.getRequestMethod() + " " + ex.getRequestURI().getPath() + " " + code);
            ex.getRequestBody().readAllBytes();
            ex.sendResponseHeaders(code, -1);
            ex.close();
        });
        srv.start();
        try {
            String adr = "http://127.0.0.1:" + srv.getAddress().getPort();
            List<Set<String>> offen = new CopyOnWriteArrayList<>();
            LiveSync s = new LiveSync(() -> new LiveSync.Zugang(adr, "geheim", "Verein"), Set.of(), m -> { }, offen::add);
            Spieltag t = new Spieltag();
            t.live = true;
            s.loesche("abc");           // Server noch aus → bleibt offen
            warte(() -> log.size() >= 1);
            Thread.sleep(200);
            assertTrue(s.offeneLoeschungen().contains("abc"));
            an[0] = true;
            s.sende(t, "Verein");       // stößt an: erst Löschung nachholen, dann senden
            warte(() -> log.stream().anyMatch(x -> x.startsWith("PUT")));
            assertTrue(log.contains("DELETE /api/spieltage/abc 204"), log.toString());
            assertTrue(log.contains("PUT /api/spieltage/" + t.id + " 204"), log.toString());
            assertTrue(s.offeneLoeschungen().isEmpty());
        } finally {
            srv.stop(0);
        }
    }

    static void warte(java.util.function.BooleanSupplier b) throws InterruptedException {
        for (int i = 0; i < 100 && !b.getAsBoolean(); i++) Thread.sleep(50);
    }
}
