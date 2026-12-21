package dev.parkview.viewer;

import java.net.URI;
import java.net.URLEncoder;
import java.util.regex.*;

final class Request {
    static String passengerVideo(String input) {
        String url = target(input);
        return url != null && url.startsWith("https://m.youtube.com/watch?v=") ? url : null;
    }

    static String target(String raw) {
        if (raw == null || raw.length()>2048) return null;
        String text = raw.trim();
        if (text.isEmpty()) return null;
        if (text.matches("(?i)^(www[.]|m[.])?(youtube[.]com|youtu[.]be)/.*")) text="https://"+text;
        Matcher link = Pattern.compile("(?i)https?://[^\\s]+").matcher(text);
        try {
            if (!link.find()) {
                if (text.contains("://") || text.matches("(?i)^[a-z]+:.*")) return null;
                return "https://m.youtube.com/results?search_query="+URLEncoder.encode(text,"UTF-8");
            }
            URI url = URI.create(link.group());
            if (url.getUserInfo()!=null || url.getPort()!=-1) return null;
            String host=url.getHost(), path=url.getRawPath(), id=null;
            if ("youtu.be".equalsIgnoreCase(host) && path.length()>1) id=path.substring(1);
            else if (host!=null && host.matches("(?i)(www[.]|m[.]|music[.])?youtube[.]com")) {
                if (path.matches("/(shorts|embed|live)/[^/]+")) id=path.substring(path.lastIndexOf('/')+1);
                if ("/watch".equals(path) && url.getRawQuery()!=null)
                    for (String part:url.getRawQuery().split("&")) if(part.startsWith("v=")) id=part.substring(2);
            }
            return Library.valid(id) ? "https://m.youtube.com/watch?v="+id : null;
        } catch (Exception invalid) { return null; }
    }
}
