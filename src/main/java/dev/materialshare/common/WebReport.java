package dev.materialshare.common;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * What the web page shows, as JSON: only what the owner of the link may see (the projects they took part in; every
 * project for an operator). Read only: nothing here changes a project.
 */
public final class WebReport {
    private WebReport() {
    }

    /** A player took part in a project when they did anything in it or have (or had) an item of it. */
    public static boolean takesPart(Project project, UUID player) {
        if (project.activity().containsKey(player)) {
            return true;
        }
        for (Entry e : project.items().values()) {
            if (e.claims().containsKey(player) || e.targets().containsKey(player)) {
                return true;
            }
        }
        return false;
    }

    public static List<Project> visible(Collection<Project> all, UUID viewer, boolean admin) {
        List<Project> out = new ArrayList<>();
        for (Project p : all) {
            if (admin || takesPart(p, viewer)) {
                out.add(p);
            }
        }
        return out;
    }

    /**
     * @param names    player names by id (unknown ids are shown shortened)
     * @param itemName the name of an item id as the server knows it
     */
    public static String json(Collection<Project> all, UUID viewer, boolean admin, Map<UUID, String> names,
            Function<String, String> itemName, long now) {
        return json(all, viewer, admin, names, itemName, now, name -> Eta.Guess.NONE);
    }

    /** With the guessed day of completion of each project ({@link Eta}). */
    public static String json(Collection<Project> all, UUID viewer, boolean admin, Map<UUID, String> names,
            Function<String, String> itemName, long now, Function<String, Eta.Guess> eta) {
        JsonObject root = new JsonObject();
        root.addProperty("time", now);
        root.addProperty("viewer", nameOf(names, viewer));
        root.addProperty("admin", admin);
        JsonArray projects = new JsonArray();
        for (Project p : visible(all, viewer, admin)) {
            JsonObject o = project(p, viewer, names, itemName);
            Eta.Guess g = eta.apply(p.name());
            if (g.known()) {
                o.addProperty("etaAt", g.at());
                o.addProperty("etaPerDay", g.perDay());
            }
            projects.add(o);
        }
        root.add("projects", projects);
        return root.toString();
    }

    private static JsonObject project(Project p, UUID viewer, Map<UUID, String> names, Function<String, String> itemName) {
        JsonObject o = new JsonObject();
        o.addProperty("name", p.name());
        o.addProperty("archived", p.archived());
        o.addProperty("note", p.note());
        o.addProperty("required", p.totalRequired());
        o.addProperty("collected", p.totalCollected());
        o.addProperty("placed", p.totalPlaced());
        Map<String, Integer> placed = p.placedTotals();
        long last = 0;
        for (long t : p.activity().values()) {
            last = Math.max(last, t);
        }
        o.addProperty("lastActive", last);
        JsonArray items = new JsonArray();
        for (Map.Entry<String, Entry> me : p.items().entrySet()) {
            Entry e = me.getValue();
            JsonObject i = new JsonObject();
            i.addProperty("id", me.getKey());
            i.addProperty("name", itemName.apply(me.getKey()));
            i.addProperty("required", e.required());
            i.addProperty("collected", Math.min(e.collectedTotal(), Integer.MAX_VALUE));
            i.addProperty("placed", placed.getOrDefault(me.getKey(), 0));
            i.addProperty("priority", e.priority());
            i.addProperty("mine", e.claims().containsKey(viewer));
            JsonArray people = new JsonArray();
            for (Map.Entry<UUID, Integer> c : e.claims().entrySet()) {
                JsonObject person = new JsonObject();
                person.addProperty("name", nameOf(names, c.getKey()));
                person.addProperty("collected", c.getValue());
                person.addProperty("target", e.targetOf(c.getKey()));
                people.add(person);
            }
            i.add("people", people);
            items.add(i);
        }
        o.add("items", items);
        JsonArray zones = new JsonArray();
        for (Zone z : p.zones()) {
            JsonObject zo = new JsonObject();
            zo.addProperty("name", z.name());
            zo.addProperty("from", z.fromLayer());
            zo.addProperty("to", z.toLayer());
            zo.addProperty("required", z.totalRequired());
            zo.addProperty("collected", z.collected(p));
            zones.add(zo);
        }
        o.add("zones", zones);
        List<Stats.PlayerStat> stats = Stats.byPlayer(p);
        JsonArray people = new JsonArray();
        for (Stats.PlayerStat s : stats) {
            JsonObject so = new JsonObject();
            so.addProperty("name", nameOf(names, s.player()));
            so.addProperty("collected", s.collected());
            so.addProperty("items", s.items());
            so.addProperty("done", s.itemsDone());
            so.addProperty("share", Stats.share(s, stats));
            people.add(so);
        }
        o.add("people", people);
        return o;
    }

    private static String nameOf(Map<UUID, String> names, UUID id) {
        String n = names.get(id);
        return n != null ? n : id.toString().substring(0, 8);
    }
}
