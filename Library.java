package dev.parkview.viewer;

import java.util.LinkedHashMap;
import java.util.Base64;
import java.nio.charset.StandardCharsets;

final class Library {
    final LinkedHashMap<String,String> items = new LinkedHashMap<>();
    static boolean valid(String id) { return id != null && id.matches("[a-zA-Z0-9_-]{11}"); }
    void add(String id, String title) {
        if (!valid(id)) return;
        if (title == null || title.trim().isEmpty()) title = id;
        items.put(id,title.substring(0,Math.min(title.length(),120)).replaceAll("[\\p{Cntrl}\\p{Cf}]"," "));
        if (items.size()>50) items.remove(items.keySet().iterator().next());
    }
    String encode() {
        StringBuilder out = new StringBuilder();
        items.forEach((id,title)->out.append(id).append(':')
            .append(Base64.getEncoder().encodeToString(title.getBytes(StandardCharsets.UTF_8))).append('\n'));
        return out.toString();
    }
    void restore(String data) {
        items.clear();
        for (String line : data.split("\n")) {
            if (line.indexOf(':') != 11) continue;
            try { add(line.substring(0,11),new String(Base64.getDecoder().decode(line.substring(12)),StandardCharsets.UTF_8)); }
            catch (IllegalArgumentException ignored) {}
        }
    }
}
