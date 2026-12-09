package dev.materialshare.client;

import dev.materialshare.common.Eta;
import dev.materialshare.common.Packets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What the server tells about projects beyond their items: the guessed day of completion, the release rules, and where the others are. */
public final class ClientExtras {
    private static final Map<String, Eta.Guess> ETA = new HashMap<>();
    private static final Map<String, Packets.ReleaseRules> RULES = new HashMap<>();
    private static List<Packets.Position> positions = List.of();
    private static long positionsAt;
    private static int version;

    private ClientExtras() {
    }

    static int version() {
        return version;
    }

    static void setEta(List<Packets.EtaEntry> list) {
        ETA.clear();
        list.forEach(e -> ETA.put(e.project(), e.guess()));
        version++;
    }

    static Eta.Guess eta(String project) {
        return ETA.getOrDefault(project, Eta.Guess.NONE);
    }

    /** "about Dec 24 (120 a day)", or empty when there is no guess. */
    static String etaText(String project) {
        Eta.Guess g = eta(project);
        if (!g.known()) {
            return "";
        }
        long days = Math.max(0, (g.at() - System.currentTimeMillis()) / 86_400_000L);
        if (days > 3650) {
            return Lang.t("eta.far", g.perDay());
        }
        String date = java.time.Instant.ofEpochMilli(g.at()).atZone(java.time.ZoneId.systemDefault())
                .format(java.time.format.DateTimeFormatter.ofPattern(Lang.t("eta.dateformat")));
        return Lang.t("eta.text", date, days, g.perDay());
    }

    static void setRules(Packets.ReleaseRules rules) {
        RULES.put(rules.project(), rules);
        version++;
    }

    static Packets.ReleaseRules rules(String project) {
        return RULES.getOrDefault(project, new Packets.ReleaseRules(project, -1, 0, Map.of()));
    }

    static void setPositions(List<Packets.Position> list) {
        positions = list;
        positionsAt = System.currentTimeMillis();
    }

    /** The others' places, if fresh (the server sends them every second while the 3D preview is open). */
    static List<Packets.Position> positions() {
        return System.currentTimeMillis() - positionsAt > 3000 ? List.of() : positions;
    }

    static void clear() {
        ETA.clear();
        RULES.clear();
        positions = List.of();
        version++;
    }
}
