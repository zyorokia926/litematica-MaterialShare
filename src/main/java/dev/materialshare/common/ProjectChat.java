package dev.materialshare.common;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The chat of each project: short messages only the people of that project see, the last {@link #KEEP} of each kept. */
public final class ProjectChat {
    public static final int KEEP = 100;
    public static final int MAX_TEXT = 256;

    public record Message(long time, UUID author, String text) {
    }

    private final Map<String, Deque<Message>> byProject = new LinkedHashMap<>();

    /** Control characters and the section sign are dropped, the text cut to {@link #MAX_TEXT}; empty when nothing is left. */
    public static String clean(String text) {
        if (text == null) {
            return "";
        }
        String c = text.replaceAll("[\\p{Cntrl}§]", "").strip();
        if (c.length() > MAX_TEXT) {
            int end = MAX_TEXT;
            if (Character.isHighSurrogate(c.charAt(end - 1))) {
                end--;
            }
            c = c.substring(0, end);
        }
        return c;
    }

    /** Adds a message (already cleaned); the oldest goes when there are too many. */
    public void add(String project, Message m) {
        Deque<Message> list = byProject.computeIfAbsent(project, k -> new ArrayDeque<>());
        list.addLast(m);
        while (list.size() > KEEP) {
            list.removeFirst();
        }
    }

    public List<Message> of(String project) {
        Deque<Message> list = byProject.get(project);
        return list == null ? List.of() : new ArrayList<>(list);
    }

    public Map<String, Deque<Message>> all() {
        return byProject;
    }

    public void rename(String from, String to) {
        Deque<Message> list = byProject.remove(from);
        if (list != null) {
            byProject.put(to, list);
        }
    }
}
