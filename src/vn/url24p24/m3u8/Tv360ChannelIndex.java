package vn.url24p24.m3u8;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Tv360ChannelIndex {
    private static final String PROVIDER = "(?:vietnam|fptplay|xmltv|tv360|iptv|epg|tvg|vie|vn)";
    private static final Pattern PREFIX = Pattern.compile("^" + PROVIDER + "[ :@./_-]+");
    private static final Pattern JOINED_PREFIX = Pattern.compile("^(?:fptplay|xmltv|tv360|iptv|epg|tvg|vn)(?=[a-z0-9])");
    private static final Pattern SUFFIX = Pattern.compile("[ :@./_-]+" + PROVIDER + "$");
    private static final Pattern QUALITY = Pattern.compile("(?:fullhd|fhd|uhd|hd|sd|4k|[0-9]{3,4}p)$");
    private static final Pattern NUMBERED_LABEL = Pattern.compile("^(vtvcab|sctv) ?([0-9]+)\\b\\s*(?:[-–—]\\s*)?(.*)");
    private static final Pattern TITLE_DESCRIPTION =
        Pattern.compile("\\s*(?::| [-–—])\\s*(?:kenh|xem|tin tuc|thoi su|kho phim)\\b.*$");
    private static final Pattern VTV5_REGION = Pattern.compile(
        "^vtv ?5(?:[ -]*hd)?\\s*(?:[:|–—-]\\s*)?(?:kenh\\s+)?(?:mien\\s+)?(tay nam bo|tay nguyen)\\b.*");

    private final Map<String, List<String>> pages;
    private final Map<String, Integer> orders;
    private final Map<String, String> explicitIds = new HashMap<>();
    private final Set<String> ambiguousIds = new HashSet<>();
    private final Map<String, String> aliases = new HashMap<>();
    private final Set<String> ambiguous = new HashSet<>();

    Tv360ChannelIndex(Map<String, List<String>> pages, Map<String, Set<String>> tvgIdsByChannel,
        Map<String, Integer> orders) {
        this.pages = new HashMap<>(pages);
        this.orders = new HashMap<>(orders);
        for (String key : pages.keySet()) {
            for (String tvgId : tvgIdsByChannel.getOrDefault(key, Collections.emptySet())) {
                addUniqueKey(explicitIds, ambiguousIds, normalizeTvgId(tvgId), key);
            }
            addAlias(key, key);
            Matcher label = NUMBERED_LABEL.matcher(key);
            if (label.matches()) {
                addAlias(label.group(1) + label.group(2), key);
                String subtitle = label.group(3).trim();
                if ("vtvcab".equals(label.group(1)) && !subtitle.isEmpty()) {
                    addAlias(subtitle, key);
                    if (!subtitle.startsWith("on ")) {
                        addAlias("on " + subtitle, key);
                    }
                }
            }
        }
        addKnownAlias("vtv5hdtnb", "vtv5 tay nam bo");
        addKnownAlias("vtv5tnb", "vtv5 tay nam bo");
        addKnownAlias("vtv5hdtn", "vtv5 tay nguyen");
        addKnownAlias("vtv5tn", "vtv5 tay nguyen");
        addKnownAlias("htvcplus", "htvc+ channel b");
        addKnownAlias("htvcdulich", "htvc du lich & cuoc song");
        addKnownAlias("htvcdulichcuocsong", "htvc du lich & cuoc song");
        addKnownAlias("onstyle", "vtvcab12");
        addKnownAlias("onkids", "vtvcab21");
        addKnownAlias("onlife", "vtvcab22");
        addKnownAlias("ongolf", "vtvcab23");
        addKnownAlias("ono2tv", "o2tv");
        addKnownAlias("vtvcab7", "o2tv");
        addKnownAlias("htvc hd: kenh phim truyen, gameshow va giai tri tong hop", "htvc+ channel b");
        addKnownAlias("kenh truyen hinh ha noi h1", "ha noi 1");
        addKnownAlias("kenh truyen hinh ha noi h2", "ha noi 2");
        addKnownAlias("can tho tv (thtp)", "can tho 1");
        addKnownAlias("kenh truyen hinh lam dong online", "lam dong 1");
        addKnownAlias("kenh truyen hinh da nang - quang nam online", "da nang 1");
        addKnownAlias("truyen hinh an giang - kenh truyen hinh an giang - kien giang hom nay", "an giang 2");
        addKnownAlias("truyen hinh cao bang", "cao bang");
        addKnownAlias("kenh truyen hinh ha tinh online", "ha tinh");
        addKnownAlias("quang ngai tv", "quang ngai");
        addKnownAlias("kenh truyen hinh quang ninh online", "quang ninh 1");
        addKnownAlias("kenh truyen hinh quang tri - quang binh", "quang tri");
        addKnownAlias("thai nguyen tv (tht)", "thai nguyen");
        addKnownAlias("kenh truyen hinh dak lak", "dak lak");
    }

    List<String> pages(String key) {
        return pages.getOrDefault(key, Collections.emptyList());
    }

    String resolve(String tvgId, String name) {
        String code = normalizeTvgId(tvgId);
        String key = explicitIds.get(code);
        if (key == null && !ambiguousIds.contains(code)) {
            key = resolveId(code);
        }
        return key == null ? lookup(PlaylistMaintenance.channelKey(name)) : key;
    }

    int orderForName(String name) {
        String key = resolve(null, name);
        return key == null ? -1 : orders.getOrDefault(key, -1);
    }

    static String normalizeTvgId(String id) {
        String code = id == null ? "" : id.trim();
        if (code.startsWith("#")) {
            code = code.substring(1).trim();
        }
        return code.toLowerCase(Locale.ROOT);
    }

    String resolvePlayerName(String name) {
        String label = PlaylistMaintenance.playerChannelKey(name);
        Matcher region = VTV5_REGION.matcher(label);
        if (region.matches()) {
            return lookup("vtv5 " + region.group(1));
        }
        String key = lookup(label);
        if (key != null) {
            return key;
        }
        label = PlaylistMaintenance.playerChannelKey(TITLE_DESCRIPTION.matcher(label).replaceFirst(""));
        key = lookup(label);
        if (key != null) {
            return key;
        }
        Matcher numbered = NUMBERED_LABEL.matcher(label);
        return numbered.matches() ? lookup(numbered.group(1) + numbered.group(2)) : null;
    }

    private String resolveId(String id) {
        String text = PlaylistMaintenance.channelKey(id);
        while (!text.isEmpty()) {
            String key = lookup(text);
            if (key != null) {
                return key;
            }
            String compact = compact(text);
            String withoutQuality = QUALITY.matcher(compact).replaceFirst("");
            if (!compact.equals(withoutQuality)) {
                key = lookup(PlaylistMaintenance.channelKey(withoutQuality));
                if (key != null) {
                    return key;
                }
            }
            String bare = SUFFIX.matcher(PREFIX.matcher(text).replaceFirst("")).replaceFirst("");
            if (bare.equals(text)) {
                bare = JOINED_PREFIX.matcher(text).replaceFirst("");
                if (bare.equals(text)) {
                    break;
                }
            }
            text = bare;
        }
        return null;
    }

    private String lookup(String key) {
        String direct = lookupSimple(key);
        if (direct != null) {
            return direct;
        }
        // Playlist labels sometimes combine an alias and the catalog title,
        // for example "On Golf | VTVcab 23". If exactly one part resolves,
        // treat the whole label as that same channel without changing its name.
        String match = null;
        for (String part : key.split("\\s*[|]+\\s*")) {
            String candidate = lookupSimple(part.trim());
            if (candidate == null) {
                continue;
            }
            if (match != null && !match.equals(candidate)) {
                return null;
            }
            match = candidate;
        }
        return match;
    }

    private String lookupSimple(String key) {
        return pages.containsKey(key) ? key : aliases.get(compact(key));
    }

    private void addKnownAlias(String alias, String label) {
        String key = lookup(label);
        if (key != null) {
            addAlias(alias, key);
        }
    }

    private void addAlias(String alias, String key) {
        addUniqueKey(aliases, ambiguous, compact(alias), key);
    }

    private static void addUniqueKey(Map<String, String> mapping, Set<String> ambiguousKeys, String identifier,
        String key) {
        if (!identifier.isEmpty() && !ambiguousKeys.contains(identifier)) {
            String previous = mapping.putIfAbsent(identifier, key);
            if (previous != null && !previous.equals(key)) {
                mapping.remove(identifier);
                ambiguousKeys.add(identifier);
            }
        }
    }

    private static String compact(String label) {
        return label.replace("+", "plus").replace("&", "and").replaceAll("[ ._–—-]+", "");
    }
}
